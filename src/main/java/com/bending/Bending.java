package com.bending;

import com.bending.content.*;
import com.bending.entity.*;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(Bending.ID)
public class Bending {
    public static final String ID = "bending";

    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ID);
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);

    public static final RegistryObject<Block> ALTAR = BLOCKS.register("elemental_altar",
            () -> new AltarBlock(BlockBehaviour.Properties.copy(Blocks.STONE_BRICKS).strength(2f).lightLevel(s -> 10)));
    public static final RegistryObject<Block> TEMP_STONE = BLOCKS.register("bending_stone",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).noLootTable().pushReaction(PushReaction.BLOCK)));

    public static final RegistryObject<Item> ALTAR_ITEM = ITEMS.register("elemental_altar",
            () -> new BlockItem(ALTAR.get(), new Item.Properties()));
    public static final RegistryObject<Item> SCROLL = ITEMS.register("elemental_scroll",
            () -> new ScrollItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> POUCH = ITEMS.register("water_pouch",
            () -> new WaterPouchItem(new Item.Properties().durability(32)));

    public static final RegistryObject<EntityType<BendingProjectile>> PROJECTILE = ENTITIES.register("projectile",
            () -> EntityType.Builder.<BendingProjectile>of(BendingProjectile::new, MobCategory.MISC)
                    .sized(0.6f, 0.6f).clientTrackingRange(8).updateInterval(2).build("projectile"));
    public static final RegistryObject<EntityType<TornadoEntity>> TORNADO = ENTITIES.register("tornado",
            () -> EntityType.Builder.<TornadoEntity>of(TornadoEntity::new, MobCategory.MISC)
                    .sized(1.5f, 4f).clientTrackingRange(8).updateInterval(1).build("tornado"));

    public static final RegistryObject<SimpleParticleType> P_FIRE = particle("flame");
    public static final RegistryObject<SimpleParticleType> P_WATER = particle("water");
    public static final RegistryObject<SimpleParticleType> P_ICE = particle("ice");
    public static final RegistryObject<SimpleParticleType> P_STONE = particle("stone");
    public static final RegistryObject<SimpleParticleType> P_AIR = particle("air");

    private static final RegistryObject<SoundEvent>[][] ELEMENT_SOUNDS = sounds();

    private static RegistryObject<SimpleParticleType> particle(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(false));
    }

    @SuppressWarnings("unchecked")
    private static RegistryObject<SoundEvent>[][] sounds() {
        RegistryObject<SoundEvent>[][] out = new RegistryObject[4][2];
        for (Element e : Element.values()) {
            String[] names = {e.id() + "_cast", e.id() + "_hit"};
            for (int i = 0; i < 2; i++) {
                String n = names[i];
                out[e.ordinal()][i] = SOUNDS.register(n,
                        () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, n)));
            }
        }
        return out;
    }

    public static SoundEvent castSound(Element e) { return ELEMENT_SOUNDS[e.ordinal()][0].get(); }
    public static SoundEvent hitSound(Element e) { return ELEMENT_SOUNDS[e.ordinal()][1].get(); }

    public Bending() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        Network.register();
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(ALTAR_ITEM.get());
                event.accept(SCROLL.get());
                event.accept(POUCH.get());
            }
        });
    }
}
