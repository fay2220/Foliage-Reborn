"""Build Foliage Reborn against installed Forge clients or a staged offline cache."""
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
os.chdir(ROOT)
BASE = Path('build/modern')
INSTALL = Path(os.getenv('MC_HOME', Path.home() / 'curseforge/minecraft/Install'))
JDK = Path(os.getenv('JDK25', INSTALL / 'runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon'))
PACK = {'1.21.11': [75, 0], '26.2': [88, 0], '26.3': [97, 1]}
FORGE = {'1.21.11': '61.2.6', '26.2': '65.1.10', '26.3': '66.1.13'}
SHARED = ('LeafSpecies OptionalLeaves SprigMeshes LeafGeometry ClientLod LodGrid ContactField ClientContacts '
          'RainDrips LeafDrop WindLookup FoliageConfig FoliageScreen ConfigUnit LeafSize CompatibilityRow mixin/LeafRainMixin').split()
VERSION = dict(line.split('=', 1) for line in Path('gradle.properties').read_text().splitlines() if '=' in line)['forgeVersion']


def read_profile(paths):
    for path in paths:
        if path.is_file():
            return json.loads(path.read_text(encoding='utf-8-sig'))
    raise SystemExit('Missing version profile. Checked ' + ', '.join(map(str, paths)))


def adapt(text, mc):
    text = text.replace('Direction.getNearest(', 'Direction.getApproximateNearest(').replace('getMinSection()', 'getMinSectionY()')
    text = (text.replace('import net.minecraft.client.renderer.block.model.BakedQuad;', '')
            .replace('BakedQuad', 'LeafQuad').replace('ResourceLocation', 'Identifier')
            .replace('ClientPlatform.background(this, graphics, mouseX, mouseY, partial);', '')
            .replace('0xffffff : 0xffbb66', '0xffffffff : 0xffffbb66').replace('0xbbbbbb)', '0xffbbbbbb)').replace('0xb0e28d)', '0xffb0e28d)')
            .replace('camera.getPosition()', 'camera.position()').replace('camera.getEntity()', 'camera.entity()')
            .replace('getPrecipitationAt(top)', 'getPrecipitationAt(top, world.getSeaLevel())')
            .replace('ClientModels.supports(state)\n                && Minecraft.getInstance().getBlockRenderer().getBlockModel(state) instanceof LeafModel', 'ClientModels.supports(state) && FoliageConfig.RAIN.get()')
            .replace('if (!(mc.getBlockRenderer().getBlockModel(state) instanceof LeafModel model)) return false;', 'var mesh = ClientModels.geometry(world, base, state);\n        if (mesh == null) return false;')
            .replace('model.geometry(world, base, state)', 'mesh')
            .replace('var atlas = mc.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);\n        if (!(atlas instanceof TextureAtlas particles)) return false;', 'var particles = mc.getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.PARTICLES);')
            .replace('TextureSheetParticle', 'SingleQuadParticle')
            .replace('tip.z);\n        setSprite(sprite);', 'tip.z, sprite);')
            .replace('public ParticleRenderType getRenderType()', 'protected Layer getLayer()')
            .replace('ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT', 'Layer.TRANSLUCENT'))
    if 'class LeafRainMixin' in text:
        # Only suppression of the stock particle depends on this optional hook.
        text = text.split('    @Redirect(method = "m_')[0].replace('remap = false,', 'require = 0, remap = false,') + '}\n'
    if 'class FoliageScreen' in text:
        # The newer Forge event buses are wired by the port's entry point.
        for name in ('net.minecraftforge.api.distmarker.Dist', 'net.minecraftforge.client.ConfigScreenHandler',
                     'net.minecraftforge.eventbus.api.SubscribeEvent', 'net.minecraftforge.fml.ModList',
                     'net.minecraftforge.fml.common.Mod', 'net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent'):
            text = text.replace(f'import {name};\n', '')
        begin = text.index('    @SubscribeEvent\n    public static void setup(')
        end = text.index('    @SubscribeEvent\n    public static void configLoaded', begin)
        text = (text[:begin] + text[end:]).replace('    @SubscribeEvent\n', '')
        text = text.replace('@Mod.EventBusSubscriber(modid = FoliageReborn.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)\n', '')
        text = text.replace('"key.categories.misc"', 'KeyMapping.Category.MISC')
        if mc == '26.3':
            # The constructor also inserts the key into Minecraft's global key map.
            begin = text.index('    static final KeyMapping OPEN')
            end = text.index('    private final Screen parent;', begin)
            text = text[:begin] + text[end:]
    if mc != '1.21.11':
        text = (text.replace('net.minecraft.world.level.BlockAndTintGetter', 'net.minecraft.client.renderer.block.BlockAndTintGetter')
                .replace('mc.getOverlay()', 'mc.gui.overlay()')
                .replace('getMainCamera()', 'mainCamera()')
                .replace('mc.levelRenderer.setSectionDirty(p.x(), p.y(), p.z())', 'world.setSectionRangeDirty(p.x(), p.y(), p.z(), p.x(), p.y(), p.z())')
                .replace('GuiGraphics', 'GuiGraphicsExtractor').replace('render(', 'extractRenderState(')
                .replace('drawCenteredString', 'centeredText').replace('minecraft.setScreen', 'minecraft.gui.setScreen')
                .replace('mc.screen == null', 'mc.gui.screen() == null').replace('mc.setScreen', 'mc.gui.setScreen'))
    return text


def build(mc):
    d = BASE / mc
    d.mkdir(parents=True, exist_ok=True)
    old = mc == '1.21.11'
    forge_version = FORGE[mc]
    profile_names = [f'{mc}-forge-{forge_version}', f'forge-{forge_version}']
    forge = read_profile([d/'forge-version.json'] + [INSTALL/'versions'/n/(n+'.json') for n in profile_names])
    vanilla = read_profile([d/'version.json', INSTALL/'versions'/mc/(mc+'.json')])
    major = int(forge_version.split('.')[0])
    cp = {}
    forge_artifacts = {f'net.minecraftforge:forge:{mc}-{forge_version}:{kind}' for kind in ('client', 'universal')}
    for profile in (forge, vanilla):
        for lib in profile['libraries']:
            a = lib.get('downloads', {}).get('artifact')
            if not a or 'natives-' in a['path'] or 'mcp_config' in a['path']:
                continue
            for base in (BASE, INSTALL):
                f = base/'libraries'/a['path']
                if f.exists():
                    group, artifact, _, *classifier = lib['name'].split(':')
                    cp.setdefault((group, artifact, *classifier), f)
                    forge_artifacts.discard(lib['name'])
                    break
    if forge_artifacts:
        raise SystemExit('Missing installed Forge libraries: ' + ', '.join(sorted(forge_artifacts)))
    shared = Path('src/main/java/dev/foliagereborn')
    modern = Path('src/modern/java/dev/foliagereborn')
    sources = {name: shared/(name+'.java') for name in SHARED}
    for folder in (modern, modern/'mixin'):
        for f in folder.glob('*.java'):
            name = f.relative_to(modern)
            if old and f.stem in ('QuadLayout', 'RenderMixin'):
                f = modern/'legacy'/name
            sources[str(name.with_suffix(''))] = f
    with tempfile.TemporaryDirectory(dir=d) as temp:
        tmp = Path(temp)
        args = ['--release', '21', '-proc:none', '-encoding', 'UTF-8', '-d', (tmp/'classes').as_posix(),
                '-cp', '"' + os.pathsep.join(f.resolve().as_posix() for f in cp.values()) + '"']
        for name, src in sources.items():
            text = src.read_text(encoding='utf-8')
            if not src.is_relative_to(modern) or src.stem in ('ClientModels', 'WindShader'):
                text = adapt(text, mc)
            if src.stem == 'FoliageReborn' and not old:
                text = text.replace('ModList.get().getModFileById', 'ModList.getModFileById')
            if src.stem == 'ShaderMixin' and mc != '26.3':
                text = text.split('    // RenderPearl')[0] + '}\n'
            if mc == '26.3':
                text = text.replace('moving, tint, shade, 0', 'moving, moving, moving, tint, shade ? face : null, 0')
                # 26.3's key-state array cannot be indexed by the unbound key (-1).
                if src.stem == 'FoliageReborn':
                    text = text.replace('            RegisterKeyMappingsEvent.BUS.addListener(FoliageScreen::registerKeys);\n', '')
                if src.stem == 'ClientModels':
                    text = text.replace('    public static void tick(Minecraft mc)', '    private static boolean f8Held;\n\n    public static void tick(Minecraft mc)')
                    text = text.replace('        if (FoliageScreen.OPEN.consumeClick()', '        boolean f8 = com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_F8);\n'
                                        '        boolean open = f8 && !f8Held;\n        f8Held = f8;\n        if (open')
            staged = tmp/(name+'.java')
            staged.parent.mkdir(parents=True, exist_ok=True)
            staged.write_text(text, encoding='utf-8')
            args.append(staged.as_posix())
        (tmp/'args').write_text('\n'.join(args))
        subprocess.run([JDK/'bin/javac', '@'+str(tmp/'args')], check=True)
        output = Path('build/distributions')/mc/'forge'/f'foliage-reborn-forge-{mc}-{VERSION}.jar'
        output.parent.mkdir(parents=True, exist_ok=True)
        res = Path('src/main/resources')
        toml = (res/'META-INF/mods.toml').read_text(encoding='utf-8')
        for k, v in dict(loaderRange=f'[{major},)', forgeRange=f'[{forge_version},{major+1})',
                         release=VERSION, minecraftVersion=mc).items():
            toml = toml.replace('$'+'{'+k+'}', v)
        mix = dict(required=True, minVersion='0.8.7', package='dev.foliagereborn.mixin',
                   compatibilityLevel='JAVA_21', client=sorted(f.stem for f in (tmp/'mixin').glob('*.java')),
                   injectors={'defaultRequire': 1})
        pack = dict(description='Foliage Reborn', min_format=PACK[mc], max_format=PACK[mc])
        if old:
            # Forge reads the same metadata for resource format 75 and the data pack.
            # Their legacy-format cutoffs differ. mods.toml separately pins the game.
            pack.update(min_format=[64, 0], pack_format=75, supported_formats=[64, 75])
        with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED) as jar:
            jar.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\r\nMixinConfigs: foliagereborn.modern.mixins.json\r\n\r\n')
            jar.writestr('META-INF/mods.toml', toml)
            jar.writestr('foliagereborn.modern.mixins.json', json.dumps(mix))
            jar.writestr('pack.mcmeta', json.dumps(dict(pack=pack)))
            bop = Path('src/bop/resources')
            for base, folder in [(tmp/'classes', tmp/'classes'), (res, res/'assets/foliagereborn'),
                                 (bop, bop/'assets/foliagereborn/textures')]:
                for f in sorted(folder.rglob('*')):
                    if f.is_file() and 'models' not in f.parts:
                        jar.write(f, f.relative_to(base))
        print(output)


if __name__ == '__main__':
    for version in sys.argv[1:] or PACK:
        build(version)
