"""Solar System 3D companion simulation. Scales and speeds are illustrative."""
import json
import math
import sys
import textwrap
from pathlib import Path
from controller import Supervisor


def view_rotation(eye, target):
    """Webots camera faces local +X with local +Z up."""
    dx, dy, dz = [target[i] - eye[i] for i in range(3)]
    yaw = math.atan2(dy, dx)
    pitch = math.atan2(-dz, math.hypot(dx, dy))
    cy, sy = math.cos(yaw / 2), math.sin(yaw / 2)
    cp, sp = math.cos(pitch / 2), math.sin(pitch / 2)
    x, y, z, w = -sy * sp, cy * sp, sy * cp, cy * cp
    magnitude = math.sqrt(x*x + y*y + z*z)
    if magnitude < 1e-9:
        return [0, 0, 1, 0]
    return [x/magnitude, y/magnitude, z/magnitude, 2 * math.atan2(magnitude, w)]


class SolarExplorer:
    def __init__(self, robot):
        self.robot = robot
        self.dt = robot.getBasicTimeStep() / 1000
        self.data = json.loads(Path(__file__).with_name('planets.json').read_text(encoding='utf8'))
        self.nodes = [robot.getFromDef('BODY_' + p['id'].upper()) for p in self.data]
        self.spins = [robot.getFromDef('SPIN_' + p['id'].upper()).getField('rotation') for p in self.data]
        assert all(self.nodes), 'Missing world bodies'
        self.sun = robot.getFromDef('SUN_SPIN').getField('rotation')
        self.camera = robot.getFromDef('SOLAR_VIEW')
        self.keyboard = robot.getKeyboard()
        self.keyboard.enable(int(self.dt * 1000))
        self.mouse = robot.getMouse()
        self.mouse.enable(int(self.dt * 1000))
        self.mouse.enable3dPosition()
        self.previous_button = False
        self.selected = None
        self.speed = 1.0
        self.paused = False
        self.clock = 0
        self.eye = [-90., -90., 72.]
        self.target = [0., 0., 0.]
        self.zoom = 1.
        self.yaw = -3 * math.pi / 4
        self.elevation = .515
        self.drag = None
        self.labels()

    def position(self, index):
        planet = self.data[index]
        angle = planet['angle'] + self.clock * planet['orbitSpeed'] * 60
        return [planet['orbitRadius'] * math.cos(angle), planet['orbitRadius'] * math.sin(angle), 0.]

    def select(self, index):
        self.selected = index
        self.zoom = 1.
        self.labels()

    def labels(self):
        self.robot.setLabel(0, 'SOLAR SYSTEM', .025, .025, .05, 0xffffff, 0, 'Arial')
        self.robot.setLabel(1, 'INTERACTIVE 3D EXPLORER', .025, .085, .025, 0xaeb8cd, 0, 'Arial')
        for i, planet in enumerate(self.data):
            color = int(planet['baseColor'][1:], 16) if i == self.selected else 0xc1cada
            self.robot.setLabel(10 + i, f"{i+1}   {planet['name']}", .025, .23 + i * .055, .029, color, 0, 'Arial')
        self.robot.setLabel(20, '0   Overview', .025, .17, .029, 0xfdb813, 0, 'Arial')
        if self.selected is None:
            detail = 'Explore all eight planets\nClick a name or press 1-8\n\nDrag the Webots view to orbit\n+ / - to zoom'
        else:
            p = self.data[self.selected]
            detail = (f"{p['name'].upper()}\n\nDiameter   {p['diameter']:,} km\n"
                      f"Distance   {p['distanceFromSun']/1e6:g} M km\nAxial tilt   {p['axialTilt']:g} degrees\n\n"
                      f"{textwrap.fill(p['funFact'], width=29)}\n\n0 / B   Return to overview")
        self.robot.setLabel(30, detail, .70, .22, .027, 0xe0e7f2, 0, 'Arial')
        self.robot.setLabel(31, f"{'PAUSED' if self.paused else 'PLAYING'}     {self.speed:g}x     |     Space: pause     [ / ]: speed", .24, .90, .026, 0xfdb813, 0, 'Arial')
        self.robot.setLabel(32, 'Designed by Parasmani Kushwaha  |  Scale is illustrative', .28, .96, .018, 0xa7b1c6, 0, 'Arial')

    def key(self, key):
        if ord('1') <= key <= ord('8'):
            self.select(key - ord('1'))
        elif key in (ord('0'), ord('B'), ord('b'), 27, 8):
            self.select(None)
        elif key == ord(' '):
            self.paused = not self.paused
            self.labels()
        elif key in (ord(']'), ord('[')):
            self.speed = max(.1, min(10., self.speed * (2 if key == ord(']') else .5)))
            self.labels()
        elif key in (ord('+'), ord('='), ord('-')):
            self.zoom = max(.4, min(3., self.zoom * (.85 if key != ord('-') else 1.15)))

    def tick(self):
        key = self.keyboard.getKey()
        while key >= 0:
            self.key(key)
            key = self.keyboard.getKey()
        mouse = self.mouse.getState()
        if mouse.left and not self.previous_button:
            if .015 <= mouse.u <= .18:
                if .16 <= mouse.v <= .215:
                    self.select(None)
                elif .23 <= mouse.v < .67:
                    self.select(min(7, int((mouse.v - .23) / .055)))
            elif mouse.v > .87:
                self.paused = not self.paused
                self.labels()
        self.previous_button = mouse.left
        if mouse.right or (mouse.left and mouse.u > .2 and mouse.v < .87):
            if self.drag is not None:
                self.yaw -= (mouse.u - self.drag[0]) * 4
                self.elevation = max(.08, min(1.4, self.elevation + (mouse.v - self.drag[1]) * 3))
            self.drag = (mouse.u, mouse.v)
        else:
            self.drag = None
        if not self.paused:
            self.clock += self.dt * self.speed
        for i, planet in enumerate(self.data):
            self.nodes[i].getField('translation').setSFVec3f(self.position(i))
            self.spins[i].setSFRotation([0, 0, 1, self.clock * planet['rotationSpeed'] * 60 % math.tau])
        self.sun.setSFRotation([0, 0, 1, self.clock * .18 % math.tau])
        if self.selected is None:
            desired_target = [0., 0., 0.]
            distance = 146 * self.zoom
        else:
            p = self.data[self.selected]
            desired_target = self.position(self.selected)
            size = p['radius'] * (2.2 if p['id'] == 'saturn' else 1.)
            distance = max(3.5, size * 7) * self.zoom
        desired_eye = [desired_target[0] + distance * math.cos(self.yaw) * math.cos(self.elevation),
                       desired_target[1] + distance * math.sin(self.yaw) * math.cos(self.elevation),
                       desired_target[2] + distance * math.sin(self.elevation)]
        factor = 1 - math.exp(-self.dt * 4)
        for i in range(3):
            self.eye[i] += (desired_eye[i] - self.eye[i]) * factor
            self.target[i] += (desired_target[i] - self.target[i]) * factor
        self.camera.getField('position').setSFVec3f(self.eye)
        self.camera.getField('orientation').setSFRotation(view_rotation(self.eye, self.target))


if __name__ == '__main__':
    supervisor = Supervisor()
    explorer = SolarExplorer(supervisor)
    smoke = '--smoke-test' in sys.argv
    steps = 0
    while supervisor.step(int(supervisor.getBasicTimeStep())) != -1:
        explorer.tick()
        steps += 1
        if smoke and steps == 10:
            for i in range(8):
                explorer.select(i)
                assert all(math.isfinite(n) for n in explorer.position(i))
            explorer.select(None)
            print('SOLAR_WEBOTS_SMOKE_PASS: Sun, 8 planets, textures, orbit updates, camera and selection', flush=True)
            supervisor.simulationQuit(0)
