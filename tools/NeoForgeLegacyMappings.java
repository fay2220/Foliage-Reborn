import java.io.File;
import java.nio.file.Path;
import net.minecraftforge.srgutils.IMappingFile;

/** NeoForge 47 still uses SRG members and official class names at runtime. */
class NeoForgeLegacyMappings {
    public static void main(String[] args) throws Exception {
        var srg = IMappingFile.load(new File(args[0]));
        var moj = IMappingFile.load(new File(args[1]));
        srg.reverse().chain(moj.reverse()).write(
                Path.of(args[2], "to-named.tsrg"), IMappingFile.Format.TSRG2, false);
        moj.chain(srg).write(
                Path.of(args[2], "to-srg.tsrg"), IMappingFile.Format.TSRG2, false);
    }
}
