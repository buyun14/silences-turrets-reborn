import java.lang.classfile.ClassFile;
import java.lang.reflect.Modifier;
import java.util.jar.JarFile;
import me.moltea.unbound.gps.SatPlan;

/** Run with JDK 25 against the extracted inner unbound_pack.jar. No game bootstrap. */
class UnboundProbe {
    static void check(boolean value, String reason) {
        if (!value) throw new AssertionError(reason);
    }

    static void member(JarFile jar, String type, String name, String descriptor, boolean exposed) throws Exception {
        var entry = jar.getJarEntry("me/moltea/unbound/" + type + ".class");
        check(entry != null, type);
        try (var stream = jar.getInputStream(entry)) {
            var model = ClassFile.of().parse(stream.readAllBytes());
            var method = model.methods().stream().filter(m -> m.methodName().equalsString(name)
                    && m.methodType().equalsString(descriptor)).findFirst().orElseThrow();
            check(Modifier.isPublic(method.flags().flagsMask()) == exposed, type + "." + name);
            System.out.println(type + "." + name + " public=" + exposed);
        }
    }

    public static void main(String[] args) throws Exception {
        String level = "Lnet/minecraft/server/level/ServerLevel;";
        String ship = "Lme/moltea/unbound/space/ShipEntity;";
        String stack = "Lnet/minecraft/world/item/ItemStack;";
        try (var jar = new JarFile(args[0])) {
            member(jar, "api/travel/TravelEvents$ShipTravel", "onShipTravel",
                    "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/server/level/ServerPlayer;"
                    + level + level + "Lme/moltea/unbound/api/travel/TravelEvents$ShipLeg;)V", true);
            member(jar, "gps/GpsData", "find", "(" + level + ")Lme/moltea/unbound/gps/GpsData;", true);
            member(jar, "space/ship/ShipUpkeep", "repairs", "(" + ship + stack + ")Z", true);
            member(jar, "space/ship/ShipUpkeep", "repair",
                    "(" + ship + "Lnet/minecraft/world/entity/player/Player;" + stack + ")V", true);
            member(jar, "space/combat/Torpedoes", "shoot", "(" + level + "Lnet/minecraft/world/phys/Vec3;D)I", false);
        }
        for (int mk = 1; mk <= 4; mk++) {
            var p = SatPlan.of(mk, -1, -1, 100L);
            int center = Math.floorDiv(-1, p.span());
            check(!p.covers(center, center, 99), "before deployment");
            check(p.covers(center, center, 100), "first row");
            long end = 100L + (long)p.period() * (p.size() - 1);
            int last = p.tz0() + p.order()[p.size() - 1];
            check(!p.covers(center, last, end - 1) && p.covers(center, last, end), "last row");
            check(!p.covers(p.tx0() - 1, center, end) && !p.covers(p.tx0() + p.size(), center, end),
                    "outside plan");
            System.out.println("MK" + mk + " span=" + p.span() + " rows=" + p.size() + " OK");
        }
    }
}
