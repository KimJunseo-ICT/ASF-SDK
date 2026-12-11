"""First-person animation authoring and camera-space export for the EFT mod.
Run via Motion.ps1 in Blender 5.3. No installed add-on or auto-run scripts.
"""
import argparse
import base64
import json
import math
from pathlib import Path
import re
import sys
import tempfile
import uuid

import bpy
from mathutils import Quaternion, Vector

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/minecrafteft"
FPS = 30
SIDE = ("L", "R")
CORNERS = [(0,0,0),(1,0,0),(1,1,0),(0,1,0),(0,0,1),(1,0,1),(1,1,1),(0,1,1)]
FACES = {"north":(1,0,3,2), "south":(4,5,6,7), "west":(0,4,7,3),
         "east":(5,1,2,6), "down":(0,1,5,4), "up":(7,6,2,3)}


def collection(name):
    group = bpy.data.collections.new(name)
    bpy.context.scene.collection.children.link(group)
    return group


def link(group, name, data=None, parent=None):
    obj = bpy.data.objects.new(name, data)
    group.objects.link(obj)
    obj.parent = parent
    if data is None:
        obj.empty_display_type = 'CIRCLE'
        obj.empty_display_size = .048
        obj.show_in_front = True
    return obj


def material(name, color, texture=None):
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = (*color, 1)
    if texture:
        image = bpy.data.images.load(str(texture), check_existing=True)
        if not image.packed_file:
            image.pack()
        nodes = mat.node_tree.nodes
        node = nodes.new("ShaderNodeTexImage")
        node.image = image
        node.interpolation = 'Closest'
        node.location = (-420,300)
        nodes.active = node
        mat.node_tree.links.new(node.outputs['Color'], nodes.get('Principled BSDF').inputs['Base Color'])
    return mat


def geometry(group, name, parent, boxes, materials):
    vertices, faces, surfaces = [], [], []
    for lo, hi, sides in boxes:
        base = len(vertices)
        vertices.extend(tuple(hi[j] if corner[j] else lo[j] for j in range(3)) for corner in CORNERS)
        for side, surface in sides.items():
            faces.append(tuple(base + i for i in FACES[side]))
            surfaces.append(surface)
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    indices = {}
    uv = mesh.uv_layers.new()
    for poly, surf in zip(mesh.polygons, surfaces):
        key = surf['texture'].lstrip('#')
        if key not in indices:
            indices[key] = len(mesh.materials)
            mesh.materials.append(materials[key])
        poly.material_index = indices[key]
        a,b,c,d = surf.get('uv', (0,0,16,16))
        for index, (u,v) in zip(poly.loop_indices, ((a,d),(c,d),(c,b),(a,b))):
            uv.data[index].uv = (u/16, 1-v/16)
    return link(group, name, mesh, parent)


def item_source(item, part):
    folder = ASSETS / "models/item/injector"
    instance = json.loads((folder / f"{item}_injector_{part}.json").read_text())
    template = json.loads((folder / (instance['parent'].split('/')[-1]+'.json')).read_text())
    return template['elements'], template['textures'] | instance['textures']


def item_piece(group, control, item, part):
    elements, textures = item_source(item, part)
    materials = {}
    for key, ref in textures.items():
        if ref.startswith('#'):
            continue
        path = ASSETS / "textures" / (ref.split(':')[1]+'.png')
        materials[key] = material(f"{part} · {key}", (.57,.58,.61), path)
    for key,ref in textures.items():
        if ref.startswith("#"):
            materials[key] = materials[ref[1:]]
    # ItemDisplayContext.NONE applies the centred model at the renderer's 0.37 scale.
    def point(coords):
        return [(c - 8) * .37 / 16 for c in coords]
    boxes = [(point(e['from']), point(e['to']), e['faces']) for e in elements]
    return geometry(group, f"{item} · {part}", control, boxes, materials)


def make_arms(group, camera, grips, slim):
    data = bpy.data.armatures.new("First person")
    rig = link(group, "Shoulders", data, camera)
    bpy.context.view_layer.objects.active = rig
    rig.select_set(True)
    bpy.ops.object.mode_set(mode='EDIT')
    for side in SIDE:
        bone = data.edit_bones.new("Arm."+side)
        bone.head = (-.68 if side=='L' else .68, -.55, .045)
        bone.tail = bone.head + Vector((0,0,-.75))
    bpy.ops.object.mode_set(mode='OBJECT')
    rig.select_set(False)
    rig.display_type = 'WIRE'
    rig.hide_render = True
    data.display_type = 'STICK'
    mats = {"sleeve":material("Sleeve", (.105,.145,.185)),
            "cuff":material("Cuff", (.055,.074,.09)),
            "hand":material("Glove", (.31,.34,.36))}
    width = (.25 + (1.5 if slim else 2)) * .65 / 16
    depth = 2.25 * .65 / 16
    for side in SIDE:
        bone = rig.pose.bones["Arm."+side]
        con = bone.constraints.new('STRETCH_TO')
        con.target = grips[side]
        con.rest_length = .75
        con.volume = 'NO_VOLUME'
        con.keep_axis = 'SWING_Y'
        boxes = []
        for y0,y1,pad,key in [(-.75,-.18,0,"sleeve"),(-.18,-.143,.003,"cuff"),(-.143,0,-.009,"hand")]:
            x,z = width+pad,depth+pad
            boxes.append(((-x,y0,-z),(x,y1,z),{s:{"texture":key} for s in FACES}))
        arm = geometry(group, "Skin."+side, rig, boxes, mats)
        arm.parent_type = 'BONE'
        arm.parent_bone = bone.name
        bevel = arm.modifiers.new("Edge highlights",'BEVEL')
        bevel.width = .002
        bevel.segments = 1
    return width


def key(obj, seconds, location, rotation=None):
    frame = 1 + seconds*FPS
    obj.location = location
    obj.keyframe_insert(data_path="location", frame=frame)
    if rotation is not None:
        obj.rotation_mode = 'QUATERNION'
        if obj.rotation_quaternion.dot(rotation) < 0:
            rotation = -rotation
        obj.rotation_quaternion = rotation
        obj.keyframe_insert(data_path="rotation_quaternion", frame=frame)


def injector_action(grips, body, cap, radius):
    # Editable blocking based on InjectorMotion's timing and Ai2Motion shoulder anchors.
    # Right grip drives the body until release. The cap uses the body's local +Y axis.
    down = Vector((-.20,-.97,-.12)).normalized()
    aim = Vector((-.48,-.85,-.18)).normalized()
    up = Vector((0,1,0))
    pickup = Vector((.17,-.015,-.63))
    drawn = pickup + Vector((.09,.065,0))
    free_cap = pickup + .29*down + Vector((-.045,0,0))
    shoulder = Vector((-.68,-.55,.045))
    palm = Vector((-.012,-.16,-.68))
    def contact(left, gap):
        axis = (left-shoulder).normalized()
        skin = (-aim+axis*aim.dot(axis)).normalized()
        return shoulder.lerp(left,.88) + radius*skin - ((15.7-8)*.37/16+gap)*aim

    press = palm + Vector((0,-.022,0))
    recover = contact(palm,.15)+Vector((.12,.025,0))
    # Keep the barrel along the visible edge of the block-shaped palm.
    palm_offset = Vector((.074,-.018,-.049))
    for t,left,right,direction in [
        (0,(-.37,-.50,-.53),(.26,-.21,-.57),down),
        (.18,(-.26,-.30,-.57),(.235,-.12,-.595),down),
        (.46,pickup+.12*down,pickup,down),
        (.48,pickup+.12*down,pickup,down),
        (.76,free_cap,drawn,down),
        (.84,free_cap.lerp(palm,.27),drawn.lerp(contact(palm,.1),.27),down.lerp(aim,.23)),
        (1.03,palm,contact(palm,.1),aim),
        (1.17,press,contact(press,0),aim),
        (1.43,press,contact(press,0),aim),
        (1.60,palm,recover,aim),
        (1.64,palm,recover,aim),
        (1.98,palm+Vector((-.28,-.48,0)),recover+Vector((.19,-.38,0)),aim),
        (2,palm+Vector((-.28,-.48,0)),recover+Vector((.19,-.38,0)),aim),
    ]:
        key(grips['L'],t,left)
        key(grips['R'],t,Vector(right)+palm_offset)
        key(body,t,-palm_offset,up.rotation_difference(direction.normalized()))
    # Local translation compensates the lowering hand, so the prop keeps its own arc.
    for t in [1.72,1.80,1.90,1.98,2]:
        elapsed = t-1.64
        bpy.context.scene.frame_set(1+int(t*FPS), subframe=(t*FPS)%1)
        pos = recover + Vector((1.72*elapsed,.6*elapsed-22*elapsed**2,-.32*elapsed))
        rotation = up.rotation_difference(aim) @ Quaternion((0,0,1), -9*elapsed)
        key(body,t,pos-grips['R'].location,rotation)

    for t in [0,.48,.76,.77,.84,.92,1.02,1.14,1.25]:
        bpy.context.scene.frame_set(1+int(t*FPS), subframe=(t*FPS)%1)
        if t<=.48:
            key(cap,t,(0,0,0),Quaternion())
            continue
        fall = max(0,t-.77)
        center = free_cap + Vector((-.42*fall,-15*fall**2,.08*fall))
        rot = up.rotation_difference(down) @ Quaternion((0,0,1),6*fall)
        inv = body.rotation_quaternion.inverted()
        origin = center - rot @ Vector((0,.12,0))
        key(cap,t,inv @ (origin-grips['R'].location-body.location),inv @ rot)
    for frame,hidden in [(1,False),(39,True)]:
        cap.hide_render = hidden
        cap.keyframe_insert(data_path="hide_render", frame=frame)


def setup(args):
    if not re.fullmatch('[a-z0-9_]+', args.item):
        raise ValueError('Use an injector registry name without the _injector suffix.')
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene
    s.name = "EFT • Injector"
    s.render.fps = FPS
    s.frame_start,s.frame_end = 1,60
    s.render.resolution_x,s.render.resolution_y,s.render.resolution_percentage = 1280,720,100
    s.render.engine = 'BLENDER_WORKBENCH'
    s.display.render_aa = '8'
    s.view_settings.view_transform = 'Standard'
    s.world = bpy.data.worlds.new("Slate")
    s.world.color = (.018,.027,.038)
    s['motion_id'] = 'injector'
    s['arm_profile'] = args.arms
    s['item'] = args.item
    controls = collection("01   Motion controls")
    arms = collection("02   First-person rig")
    props = collection("03   Item meshes")
    camera = link(controls, 'First person', bpy.data.cameras.new("First person"))
    camera.rotation_euler.x = math.pi/2
    camera.data.sensor_fit = 'VERTICAL'
    camera.data.angle = math.radians(70)
    camera.data.clip_start = .01
    camera.data.clip_end = 50
    camera.data.display_size = .12
    s.camera = camera
    grips = {side:link(controls,"Grip."+side,parent=camera) for side in SIDE}
    body = link(controls,'Body',parent=grips['R'])
    cap = link(controls,'Cap',parent=body)
    radius = make_arms(arms,camera,grips,args.arms=='slim')
    item_piece(props,body,args.item,'open')
    cover = item_piece(props,cap,args.item,'cap')
    injector_action(grips,body,cap,radius)
    for f,hidden in [(1,False),(39,True)]:
        cover.hide_render = cover.hide_viewport = hidden
        for prop in ('hide_render','hide_viewport'):
            cover.keyframe_insert(data_path=prop,frame=f)
    for f,label in [(1,'Ready'),(15,'Uncap'),(24,'Separate'),(32,'Approach'),(36,'Contact'),(44,'Withdraw'),(50,'Release')]:
        s.timeline_markers.new(label,frame=f)
    s.frame_set(36)
    for area in bpy.context.screen.areas:
        if area.type=='VIEW_3D':
            space = area.spaces.active
            space.region_3d.view_perspective = 'CAMERA'
            space.region_3d.view_camera_zoom = 8
            space.overlay.show_overlays = False
            space.clip_start = .01
            shade(space.shading,args.grey)
    bpy.context.view_layer.objects.active = grips['R']
    grips['R'].select_set(True)
    shade(s.display.shading,args.grey)
    args.scene.parent.mkdir(parents=True,exist_ok=True)
    if args.scene.exists():
        raise FileExistsError(args.scene)
    s.render.filepath = '//preview/'
    bpy.ops.wm.save_as_mainfile(filepath=str(args.scene),compress=True)


def shade(style, grey):
    style.light = 'STUDIO'
    style.studio_light = 'paint.sl'
    style.color_type = 'SINGLE' if grey else 'TEXTURE'
    style.single_color = (.46,.48,.50)
    style.show_cavity = True
    style.cavity_type = 'SCREEN'
    style.curvature_ridge_factor = 1.2
    style.curvature_valley_factor = 1.1
    style.show_object_outline = False


def sample_motion(scene):
    # A separate end sample is essential for evaluating the end of the final tick.
    fps = scene.render.fps/scene.render.fps_base
    first = scene.frame_start
    duration = (scene.frame_end+1-first)/fps
    data = {'clip':scene['motion_id'],'item':scene['item'],'armProfile':scene['arm_profile'],
            'space':'camera +X right, +Y up, -Z forward','rotation':'xyzw',
            'ticks':round(duration*20),'fps':fps,'samples':[]}
    previous = {}
    for frame in range(first,scene.frame_end+2):
        scene.frame_set(frame)
        inv = scene.camera.matrix_world.inverted()
        sample = {'seconds':round((frame-first)/fps,7)}
        for name in ('Grip.L','Grip.R','Body','Cap'):
            obj = scene.objects[name]
            rot = inv @ obj.matrix_world
            q = rot.to_quaternion().normalized()
            if name in previous and q.dot(previous[name])<0:
                q.negate()
            previous[name] = q
            sample[name] = {'position':[round(v,7) for v in rot.translation],
                            'rotation':[round(v,7) for v in (q.x,q.y,q.z,q.w)],
                            'visible':not obj.hide_render}
        data['samples'].append(sample)
    return data


def blockbench_texture(sources):
    # GeckoLib items use a single texture. Pack the original tiles side by side.
    tiles = [bpy.data.images.load(str(ASSETS / 'textures' / (ref.split(':')[1]+'.png')),
                                  check_existing=True) for ref in sources]
    width, height = tiles[0].size
    if any(tuple(tile.size) != (width, height) for tile in tiles):
        raise ValueError("Injector texture tiles must have matching dimensions")
    atlas = bpy.data.images.new('Injector atlas',width=width*len(tiles),height=height,alpha=True)
    rows = [tile.pixels[:] for tile in tiles]
    stride = width * 4
    atlas.pixels[:] = [value for y in range(height) for tile in rows
                       for value in tile[y*stride:(y+1)*stride]]
    with tempfile.TemporaryDirectory() as folder:
        image = Path(folder) / 'injector.png'
        atlas.filepath_raw = str(image)
        atlas.file_format = 'PNG'
        atlas.save()
        return 'data:image/png;base64,' + base64.b64encode(image.read_bytes()).decode('ascii')


def blockbench_keys(samples, name, center):
    # Bake the two independent prop bones in camera space, relative to the
    # first body position. Blockbench inverts translation X and rotation X/Y.
    keys = []
    previous = None
    for frame in samples:
        pose = frame[name]
        x,y,z = (Vector(pose['position']) - center) * (16/.37)
        qx,qy,qz,qw = pose['rotation']
        quat = Quaternion((qw,qx,qy,qz))
        angles = quat.to_euler('ZYX',previous) if previous else quat.to_euler('ZYX')
        previous = angles
        rx,ry,rz = map(math.degrees,angles)
        channels = {'position':(-x,y,z), 'rotation':(-rx,-ry,rz)}
        if name == 'Cap':
            channels['scale'] = (float(pose['visible']),)*3
        for channel, values in channels.items():
            point = {axis:round(value,5) for axis,value in zip('xyz',values)}
            keys.append({'channel':channel,'time':frame['seconds'],'data_points':[point],
                         'interpolation':'step' if channel=='scale' else 'linear'})
    return keys


def blockbench(data, path):
    samples = data['samples']
    center = Vector(samples[0]['Body']['position'])
    item = data['item'] + '_injector'
    sources, elements, groups, animators = [], [], [], {}
    for name,part in [('Body','open'),('Cap','cap')]:
        cubes, textures = item_source(data['item'],part)
        bone = str(uuid.uuid4())
        children = []
        for cube in cubes:
            faces = {}
            for side,face in cube['faces'].items():
                ref = textures[face['texture'].lstrip('#')]
                if ref.startswith('#'):
                    ref = textures[ref[1:]]
                if ref not in sources:
                    sources.append(ref)
                offset = 16*sources.index(ref)
                u,v,s,t = face.get('uv',[0,0,16,16])
                faces[side] = {'texture':0,'uv':[offset+u,v,offset+s,t]}
            element = {'uuid':str(uuid.uuid4()),'name':part,'faces':faces,'autouv':0}
            for key in ('from','to'):
                x,y,z = cube[key]
                element[key] = [x-8,y,z-8]
            elements.append(element)
            children.append(element['uuid'])
        groups.append({'name':name,'uuid':bone,'origin':[0,8,0],'children':children})
        animators[bone] = {'name':name,'type':'bone','keyframes':blockbench_keys(samples,name,center)}
    project = {
        'meta':{'format_version':'4.10','model_format':'geckolib_model','box_uv':False},
        'name':item,'geo_name':item,'geckolib_model_type':'Item','parent':'builtin/entity',
        'resolution':{'width':16*len(sources),'height':16},
        'elements':elements,'outliner':groups,
        'textures':[{'id':'0','name':item+'.png','mode':'bitmap','source':blockbench_texture(sources)}],
        'animations':[{'name':'animation.'+item+'.use','loop':'once','snapping':data['fps'],
                       'length':samples[-1]['seconds'],'animators':animators}],
    }
    with path.open('x',encoding='utf-8') as output:
        json.dump(project,output,allow_nan=False)


def preview(s,args):
    shade(s.display.shading,args.grey)
    output = args.scene.with_suffix('')
    if args.grey:
        output = output.with_name(output.name+'-grey')
    if args.action=='still':
        s.frame_set(args.frame)
        s.render.image_settings.media_type = 'IMAGE'
        s.render.image_settings.file_format = 'PNG'
        s.render.filepath = str(output)+f'-{args.frame:03}.png'
        bpy.ops.render.render(write_still=True)
        return
    s.render.image_settings.media_type = 'VIDEO'
    s.render.image_settings.file_format = 'FFMPEG'
    s.render.ffmpeg.format = 'MPEG4'
    s.render.ffmpeg.codec = 'H264'
    s.render.ffmpeg.constant_rate_factor = 'HIGH'
    s.render.ffmpeg.ffmpeg_preset = 'GOOD'
    s.render.filepath = str(output)+'.mp4'
    bpy.ops.render.render(animation=True)


if __name__=='__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('action', choices=['create','render','export','still','blockbench'])
    parser.add_argument('scene', type=Path)
    parser.add_argument('--item', default='propital')
    parser.add_argument('--arms', default='classic',choices=['classic','slim'])
    parser.add_argument('--grey', action='store_true')
    parser.add_argument('--frame', type=int, default=36)
    args = parser.parse_args(sys.argv[sys.argv.index('--')+1:])
    if args.action=='create':
        setup(args)
    elif args.action=='export':
        data = sample_motion(bpy.context.scene)
        args.scene.with_suffix('.json').write_text(json.dumps(data,allow_nan=False,indent=2),encoding='utf-8')
    elif args.action=='blockbench':
        blockbench(sample_motion(bpy.context.scene),args.scene.with_suffix('.bbmodel'))
    else:
        preview(bpy.context.scene,args)
