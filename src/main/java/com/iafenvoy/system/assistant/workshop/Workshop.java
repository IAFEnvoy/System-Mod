package com.iafenvoy.system.assistant.workshop;

import com.iafenvoy.saturn.data.cost.Cost;
import com.iafenvoy.saturn.data.cost.context.CostContext;
import com.iafenvoy.saturn.util.codec.RegistryCodecs;
import com.iafenvoy.saturn.util.formula.FormulaContext;
import com.iafenvoy.system.agent.AgentException;
import com.iafenvoy.system.agent.AgentFailure;
import com.iafenvoy.system.agent.execution.AgentEngine;
import com.iafenvoy.system.agent.execution.ExecutionContext;
import com.iafenvoy.system.assistant.MinecraftTools;
import com.iafenvoy.system.assistant.catalog.CatalogAccess;
import com.iafenvoy.system.assistant.commerce.CommerceCosts;
import com.iafenvoy.system.data.catalog.RepairRule;
import com.iafenvoy.system.data.catalog.SalvageNumbers;
import com.iafenvoy.system.data.catalog.UpgradeRule;
import com.iafenvoy.system.data.output.ItemInspectionOutput;
import com.iafenvoy.system.data.output.RepairQuoteOutput;
import com.iafenvoy.system.data.output.UpgradeQuoteOutput;
import com.iafenvoy.system.data.store.PlayerData;
import com.iafenvoy.system.module.PlayerModule;
import com.iafenvoy.system.module.builtin.WorkshopSystemModule;
import com.iafenvoy.system.registry.SystemResourceKeys;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Game-thread quote lifetime; the agent journal persists write intent before a confirmation reaches this service.
 */
public final class Workshop implements PlayerModule {
    private static final String UPGRADE_DATA = "system:workshop_upgrade";
    private static final String UPGRADE_MODIFIER = "workshop_upgrade/";
    private final AgentEngine engine;
    private final MinecraftTools game;
    private final Salvage salvage;
    private final Map<UUID, Quote> quotes = new HashMap<>();

    public Workshop(AgentEngine engine, MinecraftTools game, Salvage salvage) {
        this.engine = engine;
        this.game = game;
        this.salvage = salvage;
    }

    public CompletionStage<RepairQuoteOutput> quote(ExecutionContext context, Identifier owner, WorkshopSystemModule module) {
        return this.game.onPlayer(context, player -> {
            ItemStack stack = player.getMainHandItem();
            if (stack.isEmpty()) throw new AgentException(AgentFailure.EMPTY_HAND);
            if (!stack.isDamageableItem() || !stack.isDamaged() || stack.getCount() != 1)
                throw new AgentException(AgentFailure.ITEM_NOT_DAMAGED);
            Optional<RepairRule> rule = module.repairs().map(options -> {
                Registry<RepairRule> registry = player.registryAccess().lookupOrThrow(SystemResourceKeys.REPAIR_RULE);
                return registry.listElements().filter(holder -> RegistryCodecs.matchesKeys(options, registry, holder.key().identifier()))
                        .filter(holder -> holder.value().enabled() && holder.value().item().test(stack))
                        .sorted(Comparator.<Holder.Reference<RepairRule>>comparingInt(holder -> holder.value().order()).reversed()
                                .thenComparing(holder -> holder.key().identifier()))
                        .map(Holder.Reference::value).findFirst()
                        .orElseThrow(() -> new AgentException(AgentFailure.CONDITION_NOT_MET));
            });
            rule.ifPresent(value -> CatalogAccess.require(player, value));
            List<Cost> costs = rule.map(RepairRule::costs)
                    .or(module::costs).orElseThrow(() -> new AgentException(AgentFailure.CAPABILITY_UNAVAILABLE));
            int damage = stack.getDamageValue();
            int maxDamage = stack.getMaxDamage();
            FormulaContext formula = FormulaContext.of(player, Map.of(
                    "repair_damage", (double) damage, "repair_max_damage", (double) maxDamage,
                    "repair_durability", (double) (maxDamage - damage) / maxDamage));
            int amount = rule.flatMap(RepairRule::restore).map(value -> {
                try {
                    return (int) Math.clamp(Math.floor(SalvageNumbers.evaluate(value, formula)), 0, damage);
                } catch (IllegalArgumentException error) {
                    throw new AgentException(AgentFailure.INVALID_INPUT, error);
                }
            }).orElse(damage);
            if (amount <= 0) throw new AgentException(AgentFailure.CONDITION_NOT_MET);
            int slot = player.getInventory().getSelectedSlot();
            CostContext paymentContext = CostContext.of(player, formula.with("repair_amount", amount), "system:repair").with("system:source", owner)
                    .withItemTarget(new WorkshopInventory(player.getInventory(), slot));
            CommerceCosts.Prepared payment = CommerceCosts.prepare(costs, player, paymentContext);
            if (payment.isFailure()) throw new AgentException(payment.failure().orElseThrow());
            ItemStackTemplate snapshot = ItemStackTemplate.fromNonEmptyStack(stack);
            Quote quote = new Quote(UUID.randomUUID().toString(), owner, slot, stack, snapshot, payment,
                    System.currentTimeMillis() + 120000, new Repair(rule, amount), null);
            this.quotes.put(context.player(), quote);
            return new RepairQuoteOutput(quote.id(), stack.getHoverName().copy(), snapshot, amount, payment.getData());
        });
    }

    public CompletionStage<ItemInspectionOutput> confirm(ExecutionContext context, String id) {
        return this.confirm(context, id, false);
    }

    public CompletionStage<UpgradeQuoteOutput> quoteUpgrade(ExecutionContext context, Identifier owner, WorkshopSystemModule module) {
        return this.game.onPlayer(context, player -> {
            ItemStack stack = player.getMainHandItem();
            if (stack.isEmpty()) throw new AgentException(AgentFailure.EMPTY_HAND);
            if (stack.getCount() != 1 || module.upgrades().isEmpty()) throw new AgentException(AgentFailure.CONDITION_NOT_MET);
            CompoundTag marker = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty(UPGRADE_DATA);
            String previous = marker.getStringOr("rule", "");
            int level = marker.getIntOr("level", 0);
            Holder.Reference<UpgradeRule> holder = player.registryAccess().lookupOrThrow(SystemResourceKeys.UPGRADE_RULE).listElements()
                    .filter(entry -> module.allowsUpgrade(player.registryAccess(), entry.key().identifier()))
                    .filter(entry -> previous.isEmpty() || entry.key().identifier().toString().equals(previous))
                    .filter(entry -> entry.value().item().test(stack) && CatalogAccess.visible(player, entry.value()))
                    .sorted(Comparator.<Holder.Reference<UpgradeRule>>comparingInt(entry -> entry.value().order()).reversed()
                            .thenComparing(entry -> entry.key().identifier()))
                    .filter(entry -> CatalogAccess.usable(player, entry.value()))
                    .findFirst().orElseThrow(() -> new AgentException(AgentFailure.CONDITION_NOT_MET));
            UpgradeRule rule = holder.value();
            if (level < 0 || level >= rule.levels().size()) throw new AgentException(AgentFailure.UPGRADE_MAX_LEVEL);
            Identifier ruleId = holder.key().identifier();
            UpgradeRule.Level next = rule.levels().get(level);
            int slot = player.getInventory().getSelectedSlot();
            CostContext paymentContext = CostContext.of(player, "system:upgrade").with("system:source", owner)
                    .withItemTarget(new WorkshopInventory(player.getInventory(), slot));
            CommerceCosts.Prepared payment = CommerceCosts.prepare(next.costs(), player, paymentContext);
            if (payment.isFailure()) throw new AgentException(payment.failure().orElseThrow());
            ItemStack upgraded = previewUpgrade(stack, ruleId, level + 1, next);
            ItemStackTemplate before = ItemStackTemplate.fromNonEmptyStack(stack);
            Quote quote = new Quote(UUID.randomUUID().toString(), owner, slot, stack, before, payment,
                    System.currentTimeMillis() + 120000, null, new Upgrade(rule, upgraded));
            this.quotes.put(context.player(), quote);
            return new UpgradeQuoteOutput(quote.id(), rule.label(), before, ItemStackTemplate.fromNonEmptyStack(upgraded),
                    level + 1, payment.getData());
        });
    }

    private static ItemStack previewUpgrade(ItemStack original, Identifier rule, int level, UpgradeRule.Level next) {
        ItemStack stack = original.copy();
        ItemAttributeModifiers attributes = new ItemAttributeModifiers(stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .modifiers().stream().filter(entry -> !entry.modifier().id().getNamespace().equals("system")
                        || !entry.modifier().id().getPath().startsWith(UPGRADE_MODIFIER)).toList());
        Identifier item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (int i = 0; i < next.bonuses().size(); i++) {
            UpgradeRule.Bonus bonus = next.bonuses().get(i);
            Identifier id = Identifier.fromNamespaceAndPath("system", UPGRADE_MODIFIER + item.getNamespace() + "/" + item.getPath() + "/" + i);
            attributes = attributes.withModifierAdded(bonus.attribute(), new AttributeModifier(id, bonus.amount(), bonus.operation()), bonus.slot());
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag marker = new CompoundTag();
            marker.putString("rule", rule.toString());
            marker.putInt("level", level);
            tag.put(UPGRADE_DATA, marker);
        });
        return stack;
    }

    public CompletionStage<ItemInspectionOutput> confirmUpgrade(ExecutionContext context, String id) {
        return this.confirm(context, id, true);
    }

    private CompletionStage<ItemInspectionOutput> confirm(ExecutionContext context, String id, boolean upgrade) {
        return this.game.onPlayer(context, player -> {
            Quote quote = this.quotes.get(context.player());
            if (quote == null || !quote.id().equals(id) || quote.expires() < System.currentTimeMillis()
                    || (quote.upgrade() == null) == upgrade || !this.engine.moduleEnabled(context.player(), quote.owner()))
                throw new AgentException(AgentFailure.STALE_QUOTE);
            ItemStack stack = player.getMainHandItem();
            if (quote.slot() != player.getInventory().getSelectedSlot() || stack != quote.target()
                    || !ItemStack.matches(stack, quote.snapshot()))
                throw new AgentException(AgentFailure.STALE_QUOTE);
            if (upgrade) CatalogAccess.require(player, quote.upgrade().rule());
            else quote.repair().rule().ifPresent(rule -> CatalogAccess.require(player, rule));
            // Consume before charging: another request, cancellation or uncertain payment can never charge this quote twice.
            this.quotes.remove(context.player());
            AtomicBoolean touched = new AtomicBoolean();
            try {
                quote.payment().pay(player, touched);
                if (player.getMainHandItem() != stack || !ItemStack.matches(stack, quote.snapshot()))
                    throw new AgentException(AgentFailure.EFFECT_UNKNOWN);
                ItemStack result;
                if (upgrade) {
                    result = quote.upgrade().result();
                    player.getInventory().setItem(quote.slot(), result);
                } else {
                    stack.setDamageValue(stack.getDamageValue() - quote.repair().amount());
                    result = stack;
                }
                player.getInventory().setChanged();
                player.containerMenu.broadcastChanges();
                return ItemInspectionOutput.of(result);
            } catch (RuntimeException error) {
                if (touched.get()) throw new AgentException(AgentFailure.EFFECT_UNKNOWN, error);
                throw error;
            }
        });
    }

    @Override
    public Session login(ServerPlayer player) {
        Session salvage = this.salvage.login(player);
        return new Session() {
            @Override
            public void initialize(PlayerData data) {
                salvage.initialize(data);
            }

            @Override
            public void close() {
                Workshop.this.quotes.remove(player.getUUID());
                salvage.close();
            }
        };
    }

    @Override
    public void tick() {
        long now = System.currentTimeMillis();
        this.quotes.values().removeIf(quote -> quote.expires() < now);
    }

    @Override
    public void close() {
        this.quotes.clear();
    }

    private record Quote(String id, Identifier owner, int slot, ItemStack target, ItemStackTemplate snapshot,
                         CommerceCosts.Prepared payment, long expires, Repair repair, Upgrade upgrade) {
    }

    private record Repair(Optional<RepairRule> rule, int amount) {
    }

    private record Upgrade(UpgradeRule rule, ItemStack result) {
    }
}
