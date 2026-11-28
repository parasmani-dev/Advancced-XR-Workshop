"""Keyboard and mouse navigation in the Webots planet gallery."""
import math
from controller import Supervisor

PLANETS = ("Mercury", "Venus", "Earth", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune")


class Explorer:
    def __init__(self, robot):
        self.robot = robot
        self.step_ms = int(robot.getBasicTimeStep())
        self.nodes = [robot.getFromDef(name.upper()) for name in PLANETS]
        self.positions = [node.getField("translation").getSFVec3f() for node in self.nodes]
        self.spin = [robot.getFromDef("SPIN_" + name.upper()).getField("rotation") for name in PLANETS]
        self.camera = robot.getFromDef("VIEW")
        self.keyboard = robot.getKeyboard()
        self.mouse = robot.getMouse()
        self.keyboard.enable(self.step_ms)
        self.mouse.enable(self.step_ms)
        self.mouse.enable3dPosition()
        self.was_down = False
        self.selected = None
        self.show(None)

    def show(self, index):
        self.selected = index
        distance = -7.8 if index is None else (-2.85 if PLANETS[index] == "Saturn" else -2.0)
        self.camera.getField("position").setSFVec3f([distance, 0, 0])
        self.camera.getField("orientation").setSFRotation([0, 0, 1, 0])
        for i, node in enumerate(self.nodes):
            if index is None:
                location = self.positions[i]
            elif i == index:
                location = [0, 0, 0]
            else:
                location = [-25, 0, 0]
            node.getField("translation").setSFVec3f(location)
        home = index is None
        self.robot.setLabel(0, "Planets AR" if home else PLANETS[index],
                            0.035, 0.035, 0.09, 0xf3eee2, 0, "Georgia")
        self.robot.setLabel(1, "Click a planet or press its number" if home else "Back to planets   [B]",
                            0.038, 0.142, 0.052, 0xb8e6df, 0, "Arial")
        self.robot.setLabel(2, "1  Mercury     2  Venus     3  Earth     4  Mars" if home else "",
                            0.038, 0.85, 0.050, 0xf3eee2)
        self.robot.setLabel(3, "5  Jupiter      6  Saturn    7  Uranus   8  Neptune" if home else "",
                            0.038, 0.905, 0.050, 0xf3eee2)

    def key(self, code):
        if ord("1") <= code <= ord("8"):
            self.show(code - ord("1"))
        elif code in (ord("B"), ord("b"), 8, 27):
            self.show(None)

    def click(self, state):
        if self.selected is not None:
            if 0.025 <= state.u <= 0.35 and 0.13 <= state.v <= 0.21:
                self.show(None)
            return
        for i, center in enumerate(self.positions):
            extent = 0.85 if PLANETS[i] == "Saturn" else 0.41
            if math.dist((state.x, state.y, state.z), center) <= extent:
                self.show(i)
                return

    def tick(self):
        key = self.keyboard.getKey()
        while key >= 0:
            self.key(key)
            key = self.keyboard.getKey()
        state = self.mouse.getState()
        if state.left and not self.was_down:
            self.click(state)
        self.was_down = state.left
        angle = (self.robot.getTime() * math.radians(12)) % math.tau
        visible = range(len(PLANETS)) if self.selected is None else (self.selected,)
        for i in visible:
            self.spin[i].setSFRotation([0, 0, 1, angle])


if __name__ == "__main__":
    supervisor = Supervisor()
    gallery = Explorer(supervisor)
    while supervisor.step(gallery.step_ms) != -1:
        gallery.tick()
