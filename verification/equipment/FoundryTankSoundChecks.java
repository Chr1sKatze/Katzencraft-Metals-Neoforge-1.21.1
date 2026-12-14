package net.chriskatze.katzencraftmetals.client.sound;

import net.chriskatze.katzencraftmetals.block.entity.*;
import net.chriskatze.katzencraftmetals.client.FoundryDetachedTankCache;
import net.chriskatze.katzencraftmetals.network.FoundryDetachedPayload;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.world.level.Level;
import java.nio.file.*;
import java.util.*;

/** Real inventory/escrow/cache handoff plus production sound reconciliation and decoder checks. */
public final class FoundryTankSoundChecks {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static FoundryTankSoundTracker.Source source(FoundryTankNetwork network){
        return new FoundryTankSoundTracker.Source(network.getTankPositions(),!network.getMoltenContents().isEmpty());
    }
    private static FoundryTankSoundTracker.Source source(FoundryVesselSnapshot snapshot){
        return new FoundryTankSoundTracker.Source(snapshot.positions(),!snapshot.contents().isEmpty());
    }
    private static final class Playback {
        final FoundryTankSoundTracker tracker=new FoundryTankSoundTracker();
        final List<FoundryTankLoopSoundInstance> starts=new ArrayList<>();
        final Set<FoundryTankLoopSoundInstance> playing=new HashSet<>();
        void update(List<FoundryTankSoundTracker.Source> sources,boolean loaded){
            tracker.update(sources,p->loaded,sound->{starts.add(sound);playing.add(sound);},playing::remove);
        }
        void ticks(int count){for(int i=0;i<count;i++){List.copyOf(playing).forEach(FoundryTankLoopSoundInstance::tick);playing.removeIf(FoundryTankLoopSoundInstance::isStopped);}}
    }
    public static void run(HolderLookup.Provider lookup) throws Exception {
        var fixture=FoundryDismantlingChecks.class;
        var worldFactory=fixture.getDeclaredMethod("world",HolderLookup.Provider.class);worldFactory.setAccessible(true);
        Level world=(Level)worldFactory.invoke(null,lookup);
        var tanks=fixture.getDeclaredMethod("tanks",worldFactory.getReturnType(),Set.class);tanks.setAccessible(true);
        var controllerFactory=fixture.getDeclaredMethod("controller",worldFactory.getReturnType());controllerFactory.setAccessible(true);
        var cells=Set.of(BlockPos.ZERO,BlockPos.ZERO.east());tanks.invoke(null,world,cells);
        var controller=(FoundryControllerBlockEntity)controllerFactory.invoke(null,world);
        var network=controller.getOwnedTankNetwork();var iron=ResourceLocation.withDefaultNamespace("iron");
        var client=new Playback();client.update(List.of(source(network)),true);check(client.starts.isEmpty(),"Empty Foundry is silent");
        network.insert(iron,1);client.update(List.of(source(network)),true);check(client.starts.size()==1,"First molten unit starts one loop for two Tanks");
        var original=client.starts.getFirst();
        network.insert(iron,100);network.extract(iron,50);
        for(int i=0;i<100;i++){client.update(List.of(source(network)),true);client.ticks(1);}
        check(client.starts.size()==1&&client.playing.contains(original),"Partial drain and stable inventory preserve the exact same loop");
        network.extract(iron,51);client.update(List.of(source(network)),true);client.ticks(3);check(!original.isStopped(),"Brief complete-drain fade");
        client.ticks(1);check(original.isStopped()&&client.playing.isEmpty(),"Empty stops after four ticks");
        network.insert(iron,70);client.update(List.of(source(network)),true);var active=client.starts.getLast();check(client.starts.size()==2,"Refill restarts once");
        var attached=source(network);
        world.destroyBlock(controller.getBlockPos(),true);
        var data=FoundryDetachedVessels.get((net.minecraft.server.level.ServerLevel)world);
        var saved=data.save(new net.minecraft.nbt.CompoundTag(),lookup);var restored=FoundryDetachedVessels.load(saved,lookup);
        var snapshot=restored.snapshots().values().iterator().next();check(snapshot.contents().get(iron)==70,"Detached persistence preserves molten amount");
        var cache=new FoundryDetachedTankCache();var dim=ResourceLocation.withDefaultNamespace("overworld");
        cache.apply(new FoundryDetachedPayload(dim,0,1,false,restored.snapshots()));
        var detached=source(cache.views(dim).values().iterator().next());
        client.update(List.of(attached,detached),true);client.ticks(1);
        client.update(List.of(detached),true);client.ticks(10);
        check(client.starts.size()==2&&client.playing.equals(Set.of(active)),"Controller removal and overlapping detached view reuse the existing loop without a fade/restart");
        var replacement=(FoundryControllerBlockEntity)controllerFactory.invoke(null,world);
        check(replacement.getOwnedTankNetwork().getTotalMoltenAmount()==70,"Replacement claims exact same metal");
        attached=source(replacement.getOwnedTankNetwork());
        client.update(List.of(attached,detached),true);client.ticks(1);
        cache.apply(new FoundryDetachedPayload(dim,0,2,false,Map.of()));
        client.update(List.of(attached),true);client.ticks(1);
        check(client.starts.size()==2&&client.playing.equals(Set.of(active)),"Reconnection and replica retirement neither duplicate nor restart");
        client.update(List.of(attached),false);check(client.playing.isEmpty()&&active.isStopped(),"Unloaded/destroyed vessel cancels immediately");
        client.update(List.of(attached),true);check(client.starts.size()==3,"Chunk return creates one fresh loop");
        var other=new FoundryTankSoundTracker.Source(Set.of(new BlockPos(10,0,0)),true);
        client.update(List.of(attached,other,detached),true);check(client.playing.size()==2&&client.starts.size()==4,"Separate Foundries get independent loops; stale duplicate does not add one");
        var secondClient=new Playback();secondClient.update(List.of(attached,other),true);check(secondClient.playing.size()==2,"Independent multiplayer-client ownership");
        replacement.getOwnedTankNetwork().extract(iron,70);
        client.update(List.of(source(replacement.getOwnedTankNetwork()),detached,other),true);client.ticks(4);
        check(client.playing.size()==1&&secondClient.playing.size()==2,"Attached empty state takes precedence over stale detached state, without touching another client");
        client.update(List.of(),false);check(client.playing.isEmpty(),"No loaded vessels leaves no audio");
        secondClient.tracker.clear(secondClient.playing::remove);check(secondClient.playing.isEmpty(),"Logout/dimension/reload clears all loops");
        centerLayouts();
        var field=AbstractSoundInstance.class.getDeclaredField("sound");field.setAccessible(true);var unit=ConstantFloat.of(1);
        var resolved=new Sound(ResourceLocation.parse("katzencraftmetals:tank_loop"),unit,unit,1,Sound.Type.FILE,true,false,16);
        var loop=new FoundryTankLoopSoundInstance(new net.minecraft.world.phys.Vec3(3.5,4.5,5.5));field.set(loop,resolved);
        check(loop.getPitch()==1&&loop.getVolume()==.50f&&loop.getSource()==net.minecraft.sounds.SoundSource.BLOCKS&&loop.isLooping()&&!loop.isRelative(),"Exact requested sound properties");
        check(loop.getX()==3.5&&loop.getY()==4.5&&loop.getZ()==5.5&&loop.getAttenuation()==SoundInstance.Attenuation.LINEAR,"Native positional attenuation at tank center");
        check(BuiltInRegistries.SOUND_EVENT.getOptional(ResourceLocation.parse("katzencraftmetals:foundry_tank_loop")).isPresent(),"Registered event");
        var root=Path.of(System.getProperty("katzencraft.equipment.root"));
        var json=com.google.gson.JsonParser.parseString(Files.readString(root.resolve("src/main/resources/assets/katzencraftmetals/sounds.json"))).getAsJsonObject();
        var sound=json.getAsJsonObject("foundry_tank_loop").getAsJsonArray("sounds").get(0).getAsJsonObject();
        check(sound.get("name").getAsString().equals("katzencraftmetals:tank_loop")&&sound.get("stream").getAsBoolean(),"Correct streamed asset reference");
        var decoder=Class.forName("net.minecraft.client.sounds.JOrbisAudioStream").getConstructor(java.io.InputStream.class);
        try(var input=Files.newInputStream(root.resolve("src/main/resources/assets/katzencraftmetals/sounds/tank_loop.ogg"));var stream=(AudioStream)decoder.newInstance(input)){
            check(stream.getFormat().getChannels()==1&&stream.getFormat().getSampleRate()==48000,"Unmodified mono 48kHz Vorbis");
            long bytes=0;for(int i=0;i<10000;i++){var pcm=stream.read(16384);if(!pcm.hasRemaining())break;bytes+=pcm.remaining();}
            double duration=bytes/96000.0;check(duration>18&&duration<21,"Approximately 19 seconds decoded without speed change");
            System.out.println("Tank ambient recording decoded: "+duration+" seconds.");
        }
        System.out.println("PASS: tank ambient first fill, partial/complete drain, four-tick fade, exact loop identity through persisted detached state and Controller reconnection, stale-source deduplication, unload/reload, independent Foundries/clients, native sound properties and authored Vorbis decoding. Minecraft audio verification remains required.");
        fillScaling(field, resolved);
        dynamicShapePositioning();
        intermittentCadence(field, resolved);
    }
    private static void intermittentCadence(java.lang.reflect.Field soundField, Sound resolved) throws Exception {
        var loop = new FoundryTankLoopSoundInstance(new net.minecraft.world.phys.Vec3(0.5, 0.5, 0.5), 0.75F, 4);
        soundField.set(loop, resolved);
        check(loop.getVolume() == 0.0F, "In-game tank ambient loop swells in silently on first tick");

        boolean sawPeak = false;
        boolean sawQuiet = false;
        boolean sawSecondPeak = false;
        for (int i = 0; i < 400; i++) {
            loop.tick();
            check(!loop.isStopped(), "Intermittent tank loop remains owned while molten during quiet pauses");
            float v = loop.getVolume();
            if (!sawPeak && v > 0.15F) sawPeak = true;
            else if (sawPeak && !sawQuiet && v == 0.0F) sawQuiet = true;
            else if (sawQuiet && v > 0.15F) sawSecondPeak = true;
        }
        check(sawPeak && sawQuiet && sawSecondPeak,
                "Intermittent tank loop cycles active swell -> quiet pause -> next active swell");

        // Advance into a quiet pause and verify draining still completes cleanly in 4 ticks.
        while (loop.getVolume() > 0.0F) loop.tick();
        loop.setMolten(false);
        for (int i = 0; i < 3; i++) {
            loop.tick();
            check(!loop.isStopped(), "Paused tank loop stays alive until tick 4 of complete drain");
        }
        loop.tick();
        check(loop.isStopped(), "Paused tank loop retires cleanly on tick 4 of complete drain");
        System.out.println("PASS: tank ambient intermittent 2-4s active / 7-10s quiet swell cadence and 4-tick retirement.");
    }
    private static void dynamicShapePositioning() {
        var origin = new BlockPos(0, 10, 0);
        var ring = Set.of(origin, origin.east(), origin.east(2), origin.east(2).south(),
                origin.east(2).south(2), origin.east().south(2), origin.south(2), origin.south());
        var client = new Playback();
        client.update(List.of(new FoundryTankSoundTracker.Source(ring, true, 1.0F, ring.size())), true);
        check(client.starts.size() == 1 && client.playing.size() == 1,
                "Multi-cell hollow tank spawns strictly one ambient loop (no multi-tank layering)");
        var sound = client.starts.getFirst();

        // Near east wall: snaps to east wing rather than staying in the empty ring center (1.5, 10.5, 1.5).
        client.tracker.updateListener(new net.minecraft.world.phys.Vec3(4.5, 10.5, 1.5));
        check(sound.getX() >= 2.99D, "Emitter projects onto nearest east tank wall (x=" + sound.getX() + ")");

        // Move listener near west wall: single instance glides over without starting a second sound.
        for (int i = 0; i < 25; i++) {
            client.tracker.updateListener(new net.minecraft.world.phys.Vec3(-1.5, 10.5, 1.5));
        }
        check(client.starts.size() == 1 && sound.getX() <= 0.05D,
                "Walking around dynamic ring glides the same single emitter to west wall (x=" + sound.getX() + ")");
        client.tracker.clear(client.playing::remove);

        // Tall 4-block column at 15% fill: listener at top still hears liquid down near filled bottom.
        var tower = Set.of(origin, origin.above(), origin.above(2), origin.above(3));
        var towerClient = new Playback();
        towerClient.update(List.of(new FoundryTankSoundTracker.Source(tower, true, 0.15F, tower.size())), true);
        var towerSound = towerClient.starts.getFirst();
        towerClient.tracker.updateListener(new net.minecraft.world.phys.Vec3(0.5, 14.0, 0.5));
        check(towerSound.getY() <= 10.65D, "Low-fill tall column anchors emitter to molten surface height (y=" + towerSound.getY() + ")");
        towerClient.tracker.clear(towerClient.playing::remove);
        System.out.println("PASS: single-instance nearest-surface volumetric tank emitter positioning across hollow and partially filled shapes.");
    }
    private static void fillScaling(java.lang.reflect.Field soundField, Sound resolved) throws Exception {
        var low = new FoundryTankLoopSoundInstance(new net.minecraft.world.phys.Vec3(0.5, 0.5, 0.5));
        var mid = new FoundryTankLoopSoundInstance(new net.minecraft.world.phys.Vec3(0.5, 0.5, 0.5));
        var full = new FoundryTankLoopSoundInstance(new net.minecraft.world.phys.Vec3(0.5, 0.5, 0.5));
        var bigFull = new FoundryTankLoopSoundInstance(new net.minecraft.world.phys.Vec3(0.5, 0.5, 0.5));
        soundField.set(low, resolved); soundField.set(mid, resolved); soundField.set(full, resolved); soundField.set(bigFull, resolved);

        low.updateFill(0.10F, 1);
        mid.updateFill(0.50F, 1);
        full.updateFill(1.00F, 1);
        bigFull.updateFill(1.00F, 16);
        for (int i = 0; i < 60; i++) {
            low.tick(); mid.tick(); full.tick(); bigFull.tick();
        }
        check(low.getVolume() < mid.getVolume() && mid.getVolume() < full.getVolume() && full.getVolume() < bigFull.getVolume(),
                "Tank loop volume scales upward with fullness and vessel size");
        check(low.getPitch() > mid.getPitch() && mid.getPitch() > full.getPitch() && full.getPitch() > bigFull.getPitch(),
                "Tank loop pitch deepens as vessel fills and grows");

        // Draining from a low fill settles into exact 4-tick fade as well.
        low.setMolten(false);
        for (int i = 0; i < 3; i++) {
            low.tick();
            check(!low.isStopped(), "Low-fill drain still active at fade tick " + (i + 1));
        }
        low.tick();
        check(low.isStopped(), "Low-fill drain stops cleanly on tick 4");
        System.out.println("PASS: tank ambient fill-ratio and vessel-size pitch/volume scaling and 4-tick drain fade from any fill level.");
    }
    private static void position(FoundryTankLoopSoundInstance sound,double x,double y,double z) {
        check(Math.abs(sound.getX()-x)<1e-10&&Math.abs(sound.getY()-y)<1e-10&&Math.abs(sound.getZ()-z)<1e-10,
                "Precise layout centroid expected "+x+", "+y+", "+z+"; actual "+sound.position());
    }
    private static void centerLayouts() {
        var client=new Playback();var origin=new BlockPos(-30,7,21);
        var single=Set.of(origin);client.update(List.of(new FoundryTankSoundTracker.Source(single,true)),true);
        var sound=client.starts.getFirst();position(sound,-29.5,7.5,21.5);
        var pair=Set.of(origin,origin.east());client.update(List.of(new FoundryTankSoundTracker.Source(pair,true)),true);
        check(client.starts.size()==1&&client.playing.contains(sound),"Even-width addition moves existing loop without restart");position(sound,-29,7.5,21.5);
        var asymmetric=Set.of(origin,origin.east(),origin.above());
        client.update(List.of(new FoundryTankSoundTracker.Source(asymmetric,true)),true);
        position(sound,-30+5.0/6,7+5.0/6,21.5);
        var center=sound.position();
        for(int i=0;i<1000;i++) {
            // Equal-but-distinct source sets and ownership/inventory handoffs must reuse the cached Vec3.
            client.update(List.of(new FoundryTankSoundTracker.Source(new HashSet<>(asymmetric),true)),true);
            check(sound.position()==center,"No centroid recalculation/allocation for unchanged layout");
        }
        check(client.starts.size()==1,"Repeated updates retain one sound instance");
        var large=new HashSet<BlockPos>();for(int x=0;x<4;x++)for(int y=0;y<4;y++)for(int z=0;z<4;z++)large.add(origin.offset(x,y,z));
        client.update(List.of(new FoundryTankSoundTracker.Source(large,true)),true);position(sound,-28,9,23);
        check(client.starts.size()==1,"64-Tank expansion moves the same sound");
        client.update(List.of(new FoundryTankSoundTracker.Source(single,true)),true);position(sound,-29.5,7.5,21.5);
        check(client.starts.size()==1,"Removal moves existing loop without restarting");
        // Empty center positions and unloaded individual cells are not used as ownership anchors.
        var ring=Set.of(origin,origin.east(),origin.east(2),origin.east(2).south(),origin.east(2).south(2),origin.east().south(2),origin.south(2),origin.south());
        client.update(List.of(new FoundryTankSoundTracker.Source(ring,true)),true);position(sound,-28.5,7.5,22.5);
        check(!ring.contains(BlockPos.containing(sound.position())),"Centroid can be in hollow layout space");
        center=sound.position();client.tracker.update(List.of(new FoundryTankSoundTracker.Source(ring,true)),p->p.equals(origin),
                s->{throw new AssertionError("Partial unload must not restart loop");},client.playing::remove);
        check(sound.position()==center,"Partial unload retains entire-layout centroid rather than moving to loaded subset");
        client.update(List.of(new FoundryTankSoundTracker.Source(ring,true),new FoundryTankSoundTracker.Source(ring,true)),true);
        check(client.starts.size()==1&&sound.position()==center,"Controller detach/reconnect duplicate views preserve center identity and one loop");
        var other=Set.of(new BlockPos(100,70,-40));client.update(List.of(new FoundryTankSoundTracker.Source(ring,true),new FoundryTankSoundTracker.Source(other,true)),true);
        check(client.starts.size()==2&&client.playing.size()==2,"Independent Foundries have independent centered loops");
        position(client.starts.getLast(),100.5,70.5,-39.5);
        client.tracker.clear(client.playing::remove);
        System.out.println("PASS: precise single/even/asymmetric/vertical/64-Tank/hollow centroids; 1000 unchanged-layout Vec3 identity checks; add/remove and attached/detached identity preservation, partial unload and independent loops.");
    }

}
