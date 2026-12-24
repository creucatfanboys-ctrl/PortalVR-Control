#!/usr/bin/env python3
"""PortalVR desktop bridge: paired Joy-Cons -> WebSocket -> Android receiver."""
import asyncio, json, socket, threading, time
import websockets

CLIENTS = set()
LATEST = {"type": "portalvr-state", "left": None, "right": None, "buttons": {}}

def lan_ip():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        return s.getsockname()[0]
    except OSError:
        return "127.0.0.1"
    finally:
        s.close()

async def handler(ws):
    CLIENTS.add(ws)
    try:
        await ws.send(json.dumps(LATEST))
        await ws.wait_closed()
    finally:
        CLIENTS.discard(ws)

async def broadcast_loop():
    while True:
        if CLIENTS:
            payload = json.dumps(LATEST, separators=(",", ":"))
            await asyncio.gather(*(c.send(payload) for c in list(CLIENTS)), return_exceptions=True)
        await asyncio.sleep(1/60)

def joycon_reader(loop):
    global LATEST
    try:
        from pyjoycon import JoyCon, get_L_id, get_R_id
        left = JoyCon(*get_L_id())
        right = JoyCon(*get_R_id())
        print("Both Joy-Cons found. Streaming buttons, sticks, accelerometer and gyro.")
    except Exception as exc:
        print("Joy-Con detection failed:", exc)
        print("Pair both Joy-Cons in Windows Bluetooth settings, then restart this script.")
        return

    while True:
        try:
            l = left.get_status()
            r = right.get_status()
            LATEST = {
                "type": "portalvr-state",
                "left": l,
                "right": r,
                "buttons": {
                    "left": l.get("buttons", {}).get("left", {}),
                    "right": r.get("buttons", {}).get("right", {}),
                    "shared": l.get("buttons", {}).get("shared", {})
                },
                "timestamp": time.time()
            }
            time.sleep(1/60)
        except Exception as exc:
            print("Joy-Con read error:", exc)
            time.sleep(1)

async def main():
    loop = asyncio.get_running_loop()
    threading.Thread(target=joycon_reader, args=(loop,), daemon=True).start()
    async with websockets.serve(handler, "0.0.0.0", 8765, ping_interval=15):
        print("\\nPortalVR PC bridge listening on port 8765")
        print("Wi-Fi address for Android:", lan_ip())
        print("USB mode: run  adb reverse tcp:8765 tcp:8765  on this PC")
        print("Then tap USB connect in PortalVR. Keep this window open.\\n")
        await broadcast_loop()

if __name__ == "__main__":
    try:
        asyncio.run(main())
    except KeyboardInterrupt:
        print("PortalVR bridge stopped.")
