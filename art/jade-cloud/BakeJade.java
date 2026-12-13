import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Reproducible conversion of original imagegen sources into textured relief models. */
public class BakeJade {
    static Path root = Path.of("resourcepack/pack/assets/ascending");
    static void write(Path p, String s) throws Exception {
        Files.createDirectories(p.getParent()); Files.writeString(p, s + "\n");
    }
    static String face(double a,double b,double c,double d) {
        return "{\"texture\":\"#t\",\"uv\":["+a+","+b+","+c+","+d+"]}";
    }
    static int depth(int c) {
        if ((c >>> 24) < 128) return 0;
        int r=(c>>16)&255,g=(c>>8)&255,b=c&255;
        return r>g*1.13 && r>b*1.5 ? 3 : g>r*1.15 && g>b*1.12 ? 2 : 1;
    }
    public static void main(String[] args) throws Exception {
        for (String kind : new String[]{"pickaxe","hoe","rod"}) {
            BufferedImage src=ImageIO.read(Path.of("art/jade-cloud/source/"+kind+".png").toFile());
            int x0=src.getWidth(),y0=src.getHeight(),x1=0,y1=0;
            for(int y=0;y<src.getHeight();y++) for(int x=0;x<src.getWidth();x++)
                if((src.getRGB(x,y)>>>24)>180) {x0=Math.min(x0,x);x1=Math.max(x1,x);y0=Math.min(y0,y);y1=Math.max(y1,y);}
            double scale=56.0/Math.max(x1-x0+1,y1-y0+1);
            int w=(int)Math.round((x1-x0+1)*scale),h=(int)Math.round((y1-y0+1)*scale);
            BufferedImage tex=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
            Graphics2D g=tex.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(src,(64-w)/2,4,(64-w)/2+w,4+h,x0,y0,x1+1,y1+1,null);g.dispose();
            for(int y=0;y<64;y++) for(int x=0;x<64;x++) {
                int c=tex.getRGB(x,y);tex.setRGB(x,y,(c>>>24)<180?0:c|0xff000000);
            }
            bake(kind,tex);
            if(kind.equals("rod")) {
                // The line and float leave the held rod when Minecraft spawns its real fishing bobber.
                int cut=(64-w)/2+(int)(w*0.80);
                for(int y=10;y<53;y++) for(int x=cut;x<64;x++) tex.setRGB(x,y,0);
                bake("rod_cast",tex);
            }
        }
    }
    static void bake(String kind,BufferedImage tex) throws Exception {
        String key="jade_cloud/"+kind,texture="ascending:item/"+key;
        Path tp=root.resolve("textures/item/"+key+".png");Files.createDirectories(tp.getParent());ImageIO.write(tex,"PNG",tp.toFile());
        ArrayList<String> elements=new ArrayList<>();
        for(int y=0;y<64;y++) for(int x=0;x<64;) {
            int dep=depth(tex.getRGB(x,y));if(dep==0){x++;continue;}
            int end=x+1;while(end<64 && depth(tex.getRGB(end,y))==dep)end++;
            double a=x/4.0,b=y/4.0,c=end/4.0,d=(y+1)/4.0;
            double thick=dep==3?0.4:dep==2?0.32:0.28;
            String faces="\"north\":"+face(c,b,a,d)+",\"south\":"+face(a,b,c,d)
                +",\"west\":"+face(a,b,a+.25,d)+",\"east\":"+face(c-.25,b,c,d)
                +",\"up\":"+face(a,b,c,d)+",\"down\":"+face(a,b,c,d);
            elements.add("{\"from\":["+a+","+(16-d)+","+(8-thick)+"],\"to\":["+c+","+(16-b)+","+(8+thick)+"],\"faces\":{"+faces+"}}");
            x=end;
        }
        String display="""
          "gui":{"rotation":[0,0,-25],"translation":[0,0,0],"scale":[1,1,1]},
          "fixed":{"rotation":[0,180,0],"scale":[1,1,1]},
          "ground":{"translation":[0,3,0],"scale":[0.55,0.55,0.55]},
          "thirdperson_righthand":{"rotation":[0,-90,-90],"translation":[0,3,1],"scale":[0.9,0.9,0.9]},
          "thirdperson_lefthand":{"rotation":[0,90,90],"translation":[0,3,1],"scale":[0.9,0.9,0.9]},
          "firstperson_righthand":{"rotation":[0,-65,-15],"translation":[0,1,0],"scale":[0.55,0.55,0.55]},
          "firstperson_lefthand":{"rotation":[0,65,15],"translation":[0,1,0],"scale":[0.55,0.55,0.55]}
          """;
        write(root.resolve("models/item/"+key+".json"),"{\"credit\":\"AscendingGens original imagegen artwork, textured relief conversion\",\"textures\":{\"t\":\""+texture+"\",\"particle\":\""+texture+"\"},\"gui_light\":\"front\",\"display\":{"+display+"},\"elements\":["+String.join(",",elements)+"]}");
        String model="{\"type\":\"minecraft:model\",\"model\":\"ascending:item/"+key+"\"}";
        if(kind.equals("rod")) model="{\"type\":\"minecraft:condition\",\"property\":\"minecraft:fishing_rod/cast\",\"on_false\":"+model+",\"on_true\":{\"type\":\"minecraft:model\",\"model\":\"ascending:item/jade_cloud/rod_cast\"}}";
        write(root.resolve("items/"+key+".json"),"{\"model\":"+model+"}");
        System.out.println(key+": "+elements.size()+" relief elements; 64x64 RGBA texture");
    }
}
