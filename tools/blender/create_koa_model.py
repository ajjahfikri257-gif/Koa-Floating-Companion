import bpy
import math
import os
import sys
import glob
# Ubuntu packages install NumPy into the system dist-packages directory;
# Blender's bundled Python does not always include that directory by default.
for package_path in glob.glob("/usr/lib/python3*/dist-packages"):
    if package_path not in sys.path:
        sys.path.append(package_path)
from mathutils import Vector

OUTPUT = os.environ.get("KOA_GLB_OUTPUT", "app/src/main/assets/models/koa.glb")
os.makedirs(os.path.dirname(OUTPUT), exist_ok=True)

# Start from a deterministic empty scene.
bpy.ops.object.select_all(action="SELECT")
bpy.ops.object.delete(use_global=False)
for datablocks in (bpy.data.materials, bpy.data.meshes, bpy.data.curves, bpy.data.images, bpy.data.actions):
    for block in list(datablocks):
        if block.users == 0:
            datablocks.remove(block)

def set_input(node, names, value):
    for name in names:
        socket = node.inputs.get(name)
        if socket is not None:
            socket.default_value = value
            return

def make_principled(name, color, roughness=0.25, metallic=0.0, alpha=1.0, transmission=0.0):
    material = bpy.data.materials.new(name)
    material.use_nodes = True
    material.diffuse_color = (*color, alpha)
    nodes = material.node_tree.nodes
    shader = nodes.get("Principled BSDF")
    set_input(shader, ["Base Color"], (*color, 1.0))
    set_input(shader, ["Roughness"], roughness)
    set_input(shader, ["Metallic"], metallic)
    set_input(shader, ["Alpha"], alpha)
    set_input(shader, ["Transmission Weight", "Transmission"], transmission)
    set_input(shader, ["Coat Weight", "Clearcoat"], 0.38)
    set_input(shader, ["Coat Roughness", "Clearcoat Roughness"], 0.16)
    if alpha < 1.0:
        try:
            material.surface_render_method = "DITHERED"
        except Exception:
            try:
                material.blend_method = "BLEND"
            except Exception:
                pass
    return material

# A packed blue-violet texture gives the jelly body a visible color gradient.
image = bpy.data.images.new("KoaBlueVioletGradient", width=256, height=256, alpha=True)
pixels = []
for y in range(256):
    t = y / 255.0
    for x in range(256):
        edge = abs((x / 255.0) - 0.5) * 0.08
        r = 0.28 + 0.22 * t + edge
        g = 0.38 - 0.10 * t
        b = 0.92 - 0.05 * t
        pixels.extend((r, g, b, 0.94))
image.pixels = pixels
image.pack()

body_mat = make_principled("Koa translucent jelly", (0.43, 0.35, 0.92), 0.18, 0.03, 0.94, 0.28)
nodes = body_mat.node_tree.nodes
links = body_mat.node_tree.links
tex = nodes.new("ShaderNodeTexImage")
tex.image = image
tex.interpolation = "Linear"
shader = nodes.get("Principled BSDF")
links.new(tex.outputs["Color"], shader.inputs["Base Color"])

eye_mat = make_principled("Warm white eyes", (0.98, 0.98, 1.0), 0.2)
pupil_mat = make_principled("Deep violet pupils", (0.075, 0.045, 0.18), 0.16)
shine_mat = make_principled("Eye highlights", (1.0, 1.0, 1.0), 0.12)
mouth_mat = make_principled("Expression dark violet", (0.13, 0.07, 0.24), 0.3)

# Main spherical body, facing the camera along local -Y.
bpy.ops.mesh.primitive_uv_sphere_add(segments=48, ring_count=32, radius=0.78, location=(0, 0, 0))
body = bpy.context.object
body.name = "Koa_Jelly_Body"
for poly in body.data.polygons:
    poly.use_smooth = True
body.data.materials.append(body_mat)
basis = body.shape_key_add(name="Basis")

def shape(name, fn):
    key = body.shape_key_add(name=name)
    for i, point in enumerate(key.data):
        key.data[i].co = fn(basis.data[i].co.copy())
    key.slider_min = 0.0
    key.slider_max = 1.0
    return key

shape("PressSquash", lambda p: Vector((p.x * 1.06, p.y, p.z * 0.88)))
shape("JumpStretch", lambda p: Vector((p.x * 0.96, p.y, p.z * 1.13)))
shape("WideStretch", lambda p: Vector((p.x * 1.30, p.y, p.z * 0.96)))
shape("WobbleLeft", lambda p: Vector((p.x - 0.055 * (p.z + 0.78), p.y, p.z)))
shape("WobbleRight", lambda p: Vector((p.x + 0.055 * (p.z + 0.78), p.y, p.z)))
shape("Recover", lambda p: Vector((p.x * 1.015, p.y, p.z * 0.99)))
shape("IdlePulse", lambda p: Vector((p.x * (1.0 + 0.012 * (p.z + 0.78)), p.y, p.z * 1.015)))

def add_eye(name, x, z, material, scale, y):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=32, ring_count=24, radius=1, location=(x, y, z))
    obj = bpy.context.object
    obj.name = name
    obj.scale = scale
    obj.data.materials.append(material)
    for poly in obj.data.polygons:
        poly.use_smooth = True
    return obj

for side, x in (("L", -0.245), ("R", 0.245)):
    add_eye("Koa_Eye_" + side, x, 0.14, eye_mat, (0.175, 0.075, 0.22), -0.70)
    add_eye("Koa_Pupil_" + side, x + 0.018, 0.125, pupil_mat, (0.087, 0.045, 0.12), -0.765)
    add_eye("Koa_Glint_" + side, x - 0.025, 0.185, shine_mat, (0.035, 0.022, 0.045), -0.805)

def add_curve(name, points, bevel, material):
    curve = bpy.data.curves.new(name, "CURVE")
    curve.dimensions = "3D"
    curve.resolution_u = 16
    curve.bevel_depth = bevel
    curve.bevel_resolution = 4
    spline = curve.splines.new("BEZIER")
    spline.bezier_points.add(len(points) - 1)
    for point, co in zip(spline.bezier_points, points):
        point.co = co
        point.handle_left_type = "AUTO"
        point.handle_right_type = "AUTO"
    obj = bpy.data.objects.new(name, curve)
    bpy.context.collection.objects.link(obj)
    obj.data.materials.append(material)
    return obj

add_curve("Koa_Smile", [(-0.105, -0.735, -0.19), (0, -0.765, -0.235), (0.105, -0.735, -0.19)], 0.014, mouth_mat)
for side, x in (("L", -0.245), ("R", 0.245)):
    add_curve("Koa_Brow_" + side, [(x - 0.105, -0.70, 0.40), (x, -0.735, 0.445), (x + 0.105, -0.70, 0.40)], 0.018, mouth_mat)

# Convert facial curves to meshes because glTF exports mesh geometry.
for obj in list(bpy.context.scene.objects):
    if obj.type == "CURVE":
        bpy.ops.object.select_all(action="DESELECT")
        obj.select_set(True)
        bpy.context.view_layer.objects.active = obj
        bpy.ops.object.convert(target="MESH")

# Export one reusable model. The shape keys are the shared deformation controls.
bpy.ops.object.select_all(action="SELECT")
bpy.context.view_layer.objects.active = body
bpy.ops.export_scene.gltf(
    filepath=OUTPUT,
    export_format="GLB",
    export_animations=False,
    export_morph=True,
    export_morph_normal=False,
    export_morph_tangent=False,
    export_apply=True,
    export_yup=True,
)
with open(OUTPUT, "rb") as stream:
    header = stream.read(4)
if header != b"glTF" or os.path.getsize(OUTPUT) < 1024:
    raise RuntimeError("Generated Koa model is not a valid GLB")
print("Created", OUTPUT, os.path.getsize(OUTPUT), "bytes")
