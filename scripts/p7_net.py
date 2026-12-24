"""Loopback-only TCP delay fixture for two local developer clients."""
import asyncio
import random
import sys
from pathlib import Path

profile = Path("neoforge/build/p7-server/p7.profile")
server, pilot = map(int, sys.argv[1:])
rng = random.Random(712)


async def relay(reader, writer):
    queue = asyncio.Queue(maxsize=256)
    clock = asyncio.get_running_loop()

    async def receive():
        while data := await reader.read(65536):
            mode = profile.read_text().strip()
            delay = {"latency": .075, "jitter": rng.uniform(.05, .10)}.get(mode, 0)
            await queue.put((clock.time() + delay, data))
        await queue.put(None)

    task = asyncio.create_task(receive())
    try:
        while entry := await queue.get():
            deadline, data = entry
            await asyncio.sleep(max(0, deadline - clock.time()))
            while profile.read_text().strip() == "pause":
                await asyncio.sleep(.01)
            writer.write(data)
            await writer.drain()
    finally:
        task.cancel()
        writer.close()


async def connect(reader, writer):
    upstream, sink = await asyncio.open_connection("127.0.0.1", server)
    await asyncio.gather(relay(reader, sink), relay(upstream, writer))


async def main():
    async with await asyncio.start_server(connect, "127.0.0.1", pilot) as listener:
        await listener.serve_forever()


asyncio.run(main())
