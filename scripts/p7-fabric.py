"""Prepare a disposable source copy for the Fabric integrated server test."""
import json
import re
import sys
import tarfile
from pathlib import Path

root = Path(sys.argv[1]).resolve()
root.mkdir(exist_ok=False)
with tarfile.open(sys.argv[2]) as archive:
    archive.extractall(root, filter="data")
src = (root / "neoforge/src/p6/java/com/silenceturrets/supply/SupplySmoke.java").read_text(encoding="utf-8")
src = re.sub(r"import net.neoforged[^;]+;\s*", "", src)
src = re.sub(r"@Mod\(.*\)\s*", "", src)
src = src.replace("public final class SupplySmoke {", "public final class SupplySmoke implements net.fabricmc.api.ClientModInitializer {")
src = src.replace("public SupplySmoke()", "@Override public void onInitializeClient()")
src = src.replace("NeoForge.EVENT_BUS.addListener(this::client)", "net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(this::client)")
src = src.replace("NeoForge.EVENT_BUS.addListener(this::server)", "net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(this::server)")
src = src.replace("ClientTickEvent.Post event", "Minecraft client")
src = src.replace("ServerTickEvent.Post e", "net.minecraft.server.MinecraftServer server").replace("var server = e.getServer();","")
target = root / "fabric/src/main/java/com/silenceturrets/supply/SupplySmoke.java"
target.parent.mkdir(parents=True, exist_ok=True)
target.write_text(src, encoding="utf-8")
metadata = root / "fabric/src/main/resources/fabric.mod.json"
mod = json.loads(metadata.read_text(encoding="utf-8"))
mod["entrypoints"]["client"].append("com.silenceturrets.supply.SupplySmoke")
metadata.write_text(json.dumps(mod, indent=2), encoding="utf-8")
options = root / "fabric/run/options.txt"
options.parent.mkdir(parents=True, exist_ok=True)
options.write_text("onboardAccessibility:false\nrenderDistance:4\n")
