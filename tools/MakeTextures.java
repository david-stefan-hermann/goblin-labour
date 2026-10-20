import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generates the 16x16 item textures from character maps. Each map draws its own outline ('o'); '.' is transparent.
 * Run from the project root: java tools/MakeTextures.java
 */
public class MakeTextures {
    static final String ASSETS = "src/main/resources/assets/goblinlabour/";

    /** Item texture name -> rows and colours ("c=RRGGBB ..."). */
    static final Map<String, Object[]> ITEMS = new LinkedHashMap<>();

    static void item(String name, String colors, String... rows) {
        ITEMS.put(name, new Object[]{rows, colors(colors)});
    }

    static Map<Character, Integer> colors(String spec) {
        Map<Character, Integer> map = new HashMap<>();
        for (String entry : spec.trim().split("\\s+")) {
            map.put(entry.charAt(0), Integer.parseInt(entry.substring(2), 16));
        }
        return map;
    }

    static {
        item("goblin_meat_pack", "d=6E2419 m=D98C76 o=4A1A14 P=F6EED8 Q=D8C8A0 q=8C7656 R=9E3A2C r=C4604C S=EDE0C0 s=A08A68",
                "................",
                ".....PS..SQ.....",
                "......SQSq......",
                "..oooooSqooooo..",
                ".orrrrrQsrrRRRo.",
                ".orRmRRSsRRmRdo.",
                ".oRRRRRPqRRRRdo.",
                ".oRRmRRSsRRRRdo.",
                ".SSQSSPSSSSQSPS.",
                ".qssssqssqssssq.",
                ".oRRRRRSqRRmRdo.",
                ".odRRmRQsRRRddo.",
                ".oddRRRSsRRdddo.",
                "..oooooPqooooo..",
                "................",
                "................");
        item("goblin_heart", "d=7A1210 o=3E0A0A R=B0221C r=E0503C S=8A2A22 s=6A1A16 W=FFC8B8 X=FF5A30",
                "................",
                ".....oo..oo.....",
                "...oooSoosooo...",
                "..orrrRooRRRRo..",
                ".orWrRRRRRRXRdo.",
                ".orrRRXRRRRRRdo.",
                ".oRRRRRXRRRRRdo.",
                ".oRRXRRRRRXRddo.",
                "..oRRRRRRRRddo..",
                "...oRRRXRRddo...",
                "....oRRRRddo....",
                ".....oRRddo.....",
                "......oddo......",
                ".......oo.......",
                "................",
                "................");
        item("goblin_skeleton", "B=B4AA8E o=4A4436 W=E8E2CC",
                ".......oo.......",
                "......oWBo......",
                "..oooooWBooooo..",
                ".oWWWWWWBBBBBBo.",
                ".oBooooWBooooBo.",
                ".oWWWWoWBoWWBBo.",
                ".oBooooWBooooBo.",
                "..oWWWoWBoWWBo..",
                "..oooooWBooooo..",
                "...oWWoWBoWBo...",
                "....oooWBooo....",
                "......oWBo......",
                "...ooWWWBBBoo...",
                "..oWWBoWBoWBBo..",
                "..oWBo....oWBo..",
                "...oo......oo...");
        item("goblin_limbs", "B=B4AA8E D=4A7834 G=6BA04A L=9ACC72 o=22381A P=F6EED8 Q=D8C8A0 q=8C7656 S=EDE0C0 s=A08A68 t=A8A8B4 W=E8E2CC",
                "o..o..oWWBo.o..o",
                "tootootLGtootoot",
                "oGoGoGoLGDGoGoGo",
                "GoGGGooLGGoGGGo.",
                "oLLGGDoLGDLLGGDo",
                ".oLGDooLGDoLGDo.",
                ".oLGDoLLGDoLGDo.",
                "ooLGDoLLGDooLGDo",
                "SSSQSSPSSSSQSPSS",
                "sqssssqssqssssqs",
                "oLGDo.oLGDooLGDo",
                ".oLGDooLGDoLGDo.",
                ".oLGoooLGLoLGDo.",
                ".oLDtLGGGDoGDo..",
                "..oDtDDDDDoLGDo.",
                "...ooooooooooo..");
        item("goblin_skin", "d=4A7834 G=6BA04A H=C8F0B0 L=A8D884 o=24401A S=C8B080",
                "................",
                "..oo........oo..",
                ".oLGo......oGGo.",
                ".oGGGooooooGGdo.",
                "..oGLSGSGGGGdo..",
                "..oLGGSGGGGHdo..",
                "...oGSGSGGGGo...",
                "...oGGGGGGHGo...",
                "...oGHGGGGGdo...",
                "...oGGGGSGSdo...",
                "..oLGGGGGSGGdo..",
                "..oGGGGGSGSHdo..",
                ".oGGdooooooGGdo.",
                ".oGdo......oddo.",
                "..oo........oo..",
                "................");
        item("raw_goblin_blank", "A=CC9A8C D=A0706A d=A0706A K=7A4A44 L=E8C0B0 N=A0706A o=5A3A34 P=9A5050",
                ".....oooooo.....",
                "....oLAAAAAo....",
                "oo.oLAAAAAADo.oo",
                "oLLAAKKAAKKADDDo",
                ".oLAAAAAAAAADDo.",
                "..ooAAANNAADoo..",
                ".....oAAADo.....",
                "...ooAAAAAAoo...",
                "..oLAoAAAAoADo..",
                "..oAAoPAAPoADo..",
                "..oAAoAAADoADo..",
                "..oLdoAAADodDo..",
                "...oooAAADooo...",
                "....oAAooADo....",
                "....oADooADo....",
                "....ooo..ooo....");
        // the blank in the inventory: asleep; goblin_blank_awake is shown in the hand and under the mouse
        item("goblin_blank", "A=6BA04A D=4A7834 d=4A7834 K=2A4A1C L=9ACC72 N=4A7834 o=22381A P=3A5A26",
                ".....oooooo.....",
                "....oLAAAAAo....",
                "oo.oLAAAAAADo.oo",
                "oLLAAKKAAKKADDDo",
                ".oLAAAAAAAAADDo.",
                "..ooAAANNAADoo..",
                ".....oAAADo.....",
                "...ooAAAAAAoo...",
                "..oLAoAAAAoADo..",
                "..oAAoPAAPoADo..",
                "..oAAoAAADoADo..",
                "..oLdoAAADodDo..",
                "...oooAAADooo...",
                "....oAAooADo....",
                "....oADooADo....",
                "....ooo..ooo....");
        item("goblin_blank_awake", "A=6BA04A B=1C1C1C D=4A7834 d=4A7834 L=9ACC72 N=4A7834 o=22381A P=3A5A26 Y=FFE45A",
                ".....oooooo.....",
                "....oLAAAAAo....",
                "oo.oLAAAAAADo.oo",
                "oLLAAYYAAYYADDDo",
                ".oLAAYBAABYADDo.",
                "..ooAAANNAADoo..",
                ".....oAAADo.....",
                "...ooAAAAAAoo...",
                "..oLAoAAAAoADo..",
                "..oAAoPAAPoADo..",
                "..oAAoAAADoADo..",
                "..oLdoAAADodDo..",
                "...oooAAADooo...",
                "....oAAooADo....",
                "....oADooADo....",
                "....ooo..ooo....");
        // the head in the inventory: asleep; goblin_head_awake is shown in the hand and under the mouse
        item("goblin_head", "D=4A7834 G=6BA04A L=9ACC72 N=3A6028 n=3E6A2E o=22381A",
                "................",
                "................",
                ".....oooooo.....",
                "....oLGGGGGo....",
                "...oLGGGGGGDo...",
                ".oooGGGGGGGGooo.",
                ".oLoGGGGGGGGoDo.",
                "..oLGnnGGnnGDo..",
                "...oGGGGGGGGo...",
                "...oGGGNNGGDo...",
                "...oGGGGGGGDo...",
                "...oGnnnnnnDo...",
                "....oGGGGGDo....",
                ".....oooooo.....",
                "................",
                "................");
        item("goblin_head_awake", "D=4A7834 G=6BA04A K=2B1B12 L=9ACC72 N=3A6028 o=22381A R=C02A2A W=E8E2CC Y=FFE45A",
                "................",
                "................",
                ".....oooooo.....",
                "....oLGGGGGo....",
                "...oLGGGGGGDo...",
                ".oooGGGGGGGGooo.",
                ".oLoGYYGGYYGoDo.",
                "..oLGYRGGRYGDo..",
                "...oGGGGGGGGo...",
                "...oGGGNNGGDo...",
                "...oGKKKKKKDo...",
                "...oGKWKKWKDo...",
                "....oGGGGGDo....",
                ".....oooooo.....",
                "................",
                "................");
        // drawn as inside pixels with an automatic outline in the drafts, so the outline is closed everywhere
        item("goblin_staff", "b=7A5530 D=4A7834 d=6E2419 G=6BA04A K=2B1B12 L=9ACC72 l=B08850 m=9E3A2C o=22381A S=EDE0C0 s=A08A68 W=E8E2CC X=FF5A30 Y=FFE45A",
                "...........oooo.",
                "..........oLGGDo",
                "..........oLYGYo",
                "..........oLGGDo",
                ".........ooGKWKo",
                "........ommoooo.",
                ".......omXmSmo..",
                "......omSmXmdo..",
                "......omXSmdo...",
                ".....olmmSdo....",
                "....olboooo.....",
                "...olbo.........",
                "..oSso..........",
                ".oSso...........",
                "olbo............",
                "obo.............");
        item("goblin_ring", "A=F2C443 a=B8861C C=D8FFFC c=4ED8D0 D=2F6A22 G=4E9A3A L=7CC45E o=5A3F0E Y=FFE45A",
                "......oooo......",
                ".....oLGGGo.....",
                ".....oYGGYo.....",
                "....ooGDDGoo....",
                "...oCoAAAAoCo...",
                "..oCcAaooaAcCo..",
                "..oAAo....oAAo..",
                ".oAAo......oaAo.",
                ".oAo........oao.",
                ".oAo........oao.",
                ".oAo........oao.",
                ".oAao......oaao.",
                "..oAao....oaao..",
                "...oAaaooaaao...",
                "....oaaaaaao....",
                ".....oooooo.....");
    }

    public static void main(String[] args) throws Exception {
        for (Map.Entry<String, Object[]> e : ITEMS.entrySet()) {
            @SuppressWarnings("unchecked")
            Map<Character, Integer> colors = (Map<Character, Integer>) e.getValue()[1];
            save(render((String[]) e.getValue()[0], colors, false), ASSETS + "textures/item/" + e.getKey() + ".png");
        }
        // the guide book comes from tools/make_book_texture.py, the mod icon (icon.png) from tools/MakeLogo.java
        System.out.println("Textures written");
    }

    static BufferedImage render(String[] rows, Map<Character, Integer> colors, boolean outline) {
        int size = rows.length;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                char c = rows[y].charAt(x);
                if (c == '.') continue;
                Integer rgb = colors.get(c);
                if (rgb == null) throw new IllegalArgumentException("No colour for '" + c + "'");
                img.setRGB(x, y, 0xFF000000 | rgb);
            }
        }
        if (!outline) return img;
        // darken opaque pixels that touch a transparent one: a cheap outline
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int argb = img.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                boolean edge = false;
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = x + d[0], ny = y + d[1];
                    if (nx < 0 || ny < 0 || nx >= size || ny >= size || (img.getRGB(nx, ny) >>> 24) == 0) edge = true;
                }
                out.setRGB(x, y, edge ? darken(argb, 0.55f) : argb);
            }
        }
        return out;
    }

    static int darken(int argb, float f) {
        int r = (int) (((argb >> 16) & 0xFF) * f);
        int g = (int) (((argb >> 8) & 0xFF) * f);
        int b = (int) ((argb & 0xFF) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static BufferedImage scale(BufferedImage src, int factor) {
        BufferedImage out = new BufferedImage(src.getWidth() * factor, src.getHeight() * factor, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                out.setRGB(x, y, src.getRGB(x / factor, y / factor));
            }
        }
        return out;
    }

    static void save(BufferedImage img, String path) throws Exception {
        File file = new File(path);
        file.getParentFile().mkdirs();
        ImageIO.write(img, "png", file);
    }
}
