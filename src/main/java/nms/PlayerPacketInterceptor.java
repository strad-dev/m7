package nms;

import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import listeners.CustomItems;
import listeners.GoldorListener;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.EquipmentSlot;
import plugin.M7;
import plugin.QuiverArrow;

import java.util.ArrayList;
import java.util.List;

public class PlayerPacketInterceptor extends ChannelDuplexHandler {
	private final Player player;
	private boolean afterClick;
	/** {@code LivingEntity.DATA_LIVING_ENTITY_FLAGS} (protected): {@code Entity} defines 0 to 7. Bit 0 is "using item". */
	private static final int LIVING_FLAGS_ID = 8;
	private final UseEcho useEcho = new UseEcho();

	public PlayerPacketInterceptor(Player player) {
		this.player = player;
	}

	@Override
	public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
		if(msg instanceof ClientboundSetEntityDataPacket pkt && pkt.id() == player.getEntityId()) {
			List<SynchedEntityData.DataValue<?>> kept = new ArrayList<>(pkt.packedItems());
			if(kept.removeIf(v -> v.id() == LIVING_FLAGS_ID && v.value() instanceof Byte flags && useEcho.swallows((flags & 1) != 0))) {
				if(kept.isEmpty()) {
					promise.trySuccess();
					return;
				}
				msg = new ClientboundSetEntityDataPacket(pkt.id(), kept);
			}
		}
		super.write(ctx, msg, promise);
	}

	@Override
	public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
		if(msg instanceof ServerboundPongPacket pong) QuiverArrow.onPong(player.getUniqueId(), pong.getId());
		if(msg instanceof ServerboundUseItemPacket use && use.hand() == InteractionHand.MAIN_HAND
				|| msg instanceof ServerboundUseItemOnPacket useOn && useOn.hand() == InteractionHand.MAIN_HAND) {
			useEcho.clicked(QuiverArrow.clientHas(player.getUniqueId()));
		} else if(msg instanceof ServerboundSetCarriedItemPacket || msg instanceof ServerboundPlayerActionPacket act
				&& act.getAction() == ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM) {
			useEcho.released();
		}
		boolean trailing = afterClick && msg instanceof ServerboundUseItemPacket;
		afterClick = msg instanceof ServerboundInteractPacket
				|| (msg instanceof ServerboundUseItemOnPacket on && on.hand() == InteractionHand.MAIN_HAND);
		if(msg instanceof ServerboundPlayerActionPacket pkt) {
			// Drop key (Q / Ctrl+Q) and bow release. DROP still goes to vanilla: CustomItems' PlayerDropItemEvent
			// handler cancels the physical drop for class players while handleDrop fires the ability. A bow RELEASE
			// is consumed and released by hand with instabuild on, so it fires without a real arrow.
			var action = pkt.getAction();
			if(action == ServerboundPlayerActionPacket.Action.DROP_ITEM) {
				Bukkit.getScheduler().runTask(M7.getInstance(), () -> {
					CustomItems.handleDrop(player, true);
					player.updateInventory();
				});
			} else if(action == ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS) {
				Bukkit.getScheduler().runTask(M7.getInstance(), () -> {
					CustomItems.handleDrop(player, false);
					player.updateInventory();
				});
			} else if(action == ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM) {
				// Ask the item, never a lore-ID list. It was hardcoded to Last Breath and Explosive Bow, so the Death
				// Bow drew and fired nothing, silently.
				if(items.ItemRegistry.of(player.getInventory().getItemInMainHand()) instanceof items.Bow bow
						&& bow.holdToDraw()) {
					// Server executor, not runTask: a same-tick slot change (vanilla stopUsingItem) ran first and ate the shot.
					MinecraftServer.getServer().execute(() -> {
						ServerPlayer sp = ((CraftPlayer) player).getHandle();
						boolean was = sp.getAbilities().instabuild;
						sp.getAbilities().instabuild = true;
						sp.releaseUsingItem();
						sp.getAbilities().instabuild = was;
					});
					return;
				}
			} else if(action == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK) {
				// Left-click ON A BLOCK: the ONLY place the client says which block (the swing has no position), so
				// block abilities (Superboom TNT) target this, not a server ray trace. The block is never broken:
				// handleCustomItems cancels the follow-up interact and onBlockBreak refuses as a backstop.
				//
				// In adventure this only arrives for can_break items (Dungeonbreaker, TNT via
				// Utils.placeAndBreakAnythingInAdventure). Verified in the 26.2 client: startDestroyBlock returns early
				// on blockActionRestricted. Vanilla's own PlayerInteractEvent fires for the same packet, same tick, and
				// the 1/tick guards collapse the two.
				//
				// Server executor: same main-thread FIFO as vanilla's handler, runs before it. Like UseItemOn below.
				net.minecraft.core.BlockPos bp = pkt.getPos();
				int bx = bp.getX(), by = bp.getY(), bz = bp.getZ();
				MinecraftServer.getServer().execute(() ->
					CustomItems.handleCustomItems(null, EquipmentSlot.HAND, player.getInventory().getItemInMainHand(),
							Action.LEFT_CLICK_BLOCK, player, player.getWorld().getBlockAt(bx, by, bz)));
			}
		}
		if(msg instanceof ServerboundAttackPacket attackPkt) {
			// 26.2 moved melee into ServerboundAttackPacket (ServerboundInteractPacket is interact/interact-at only).
			// Every attack dispatches LEFT_CLICK_AIR: EntityDamageByEntityEvent only fires when damage lands (not on
			// shielded withers or dying mobs), and no PlayerInteractEvent fires with a mob in melee range, so this is
			// what fires the beam there.
			//
			// The entity id is also the only source of an ordinary melee hit, since vanilla damage is cancelled
			// (CustomItems.onEntityDamageByEntity). meleeAttack stands down for left-click-ability items, so a beam
			// swing doesn't also melee.
			//
			// Server executor, not runTask: runTask landed a tick late, so a beam on a mob ran a tick behind a beam at
			// air and the 5-tick cooldown dropped the next click if the two alternated.
			int targetId = attackPkt.entityId();
			MinecraftServer.getServer().execute(() -> {
				CustomItems.handleCustomItems(null, EquipmentSlot.HAND, player.getInventory().getItemInMainHand(), Action.LEFT_CLICK_AIR, player);
				net.minecraft.world.entity.Entity target =
						((org.bukkit.craftbukkit.CraftWorld) player.getWorld()).getHandle().getEntityOrPart(targetId);
				if(target instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragonPart part) target = part.parentMob;
				if(target != null) CustomItems.meleeAttack(player, target.getBukkitEntity());
			});
		}
		// Right-click abilities are dispatched straight from the packet (UseItemOn -> RIGHT_CLICK_BLOCK, UseItem ->
		// RIGHT_CLICK_AIR), bypassing vanilla's same-block interact suppression. CustomItems.rightClickGate dedupes
		// against vanilla's event across a tick, since the two are separate main-thread tasks and a tick boundary can
		// fall between them.
		//
		// Server executor, not Bukkit runTask: same FIFO queue as the packet handler, so it runs just before vanilla
		// processes the packet.
		if(msg instanceof ServerboundUseItemOnPacket usePkt && usePkt.hand() == InteractionHand.MAIN_HAND) {
			net.minecraft.core.BlockPos bp = usePkt.hitResult().getBlockPos();
			int bx = bp.getX(), by = bp.getY(), bz = bp.getZ();
			MinecraftServer.getServer().execute(() -> {
				CustomItems.forgetClickTeleport(player);
				org.bukkit.Material clicked = player.getWorld().getBlockAt(bx, by, bz).getType();
				// Reset vanilla's interact dedupe (useItemOn caches the last (block, hand, item) result), so rapid
				// clicks on one block (Simon Says) each fire PlayerInteractEvent; vanilla's listener doesn't.
				//
				// Never for a LEVER: one right-click sends UseItemOn more than once and the dedupe is what makes it
				// one toggle. Without it the lever flips twice, which broke the S2 "Lights" device (reads lamp state).
				if(clicked != org.bukkit.Material.LEVER) {
					((CraftPlayer) player).getHandle().gameMode.firedInteract = false;
				}
				// Simon Says clicks straight from the packet so rapid clicks all register (1/tick in GoldorListener).
				GoldorListener.tryRegisterSimonClick(player, bx, by, bz);
				// A lever, button, clear interactable (CustomItems.takesClick) or any block vanilla would use
				// (Utils.usesBlock) owns the click, so no item ability on top. Mirrors CustomItems.onPlayerInteract's
				// guard; without it an item's right-click fired on S2 levers and hijacked the toggle.

				org.bukkit.block.Block clickedBlock = player.getWorld().getBlockAt(bx, by, bz);
				boolean takesClick = CustomItems.takesClick(clickedBlock);
				boolean vanillaUses = plugin.Utils.usesBlock(player, clickedBlock);
				if(!takesClick && !vanillaUses) {
					CustomItems.noteRightClick(player, false);
					// Vanilla's hit block, so block abilities (Superboom TNT) match vanilla's range and target.
					CustomItems.handleCustomItems(null, EquipmentSlot.HAND,
							player.getInventory().getItemInMainHand(), Action.RIGHT_CLICK_BLOCK, player, clickedBlock);
				} else if(takesClick && !vanillaUses) {
					plugin.Utils.debug(plugin.Utils.DebugType.SERVER, player, player.getName() + "'s right-click taken by " + clicked + " at " + bx + " " + by + " " + bz);
					CustomItems.noteRightClick(player, true);
				}
			});
		} else if(msg instanceof ServerboundUseItemPacket airPkt && airPkt.hand() == InteractionHand.MAIN_HAND) {
			MinecraftServer.getServer().execute(() -> {
				if(!trailing) CustomItems.forgetClickTeleport(player);
				CustomItems.RightClick trailed = CustomItems.takeTrailingClick(player, trailing);
				if(trailed != null && trailed.taken()) return;
				((CraftPlayer) player).getHandle().gameMode.firedInteract = false;
				if(trailed != null) return;
				CustomItems.handleCustomItems(null, EquipmentSlot.HAND,
						player.getInventory().getItemInMainHand(), Action.RIGHT_CLICK_AIR, player);
			});
		}
		super.channelRead(ctx, msg);
	}

}
