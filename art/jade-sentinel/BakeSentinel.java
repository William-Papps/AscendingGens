import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Maps original generated garment panels onto Minecraft's real equipment UV layout. */
public class BakeSentinel {
 static Path root=Path.of("resourcepack/pack/assets/ascending");
 static BufferedImage source;
 static boolean wanderer;
 static void write(String file,String data)throws Exception{Path p=root.resolve(file);Files.createDirectories(p.getParent());Files.writeString(p,data+"\n");}
 static void png(String file,BufferedImage im)throws Exception{Path p=root.resolve(file);Files.createDirectories(p.getParent());ImageIO.write(im,"PNG",p.toFile());}
 static void panel(BufferedImage im,int cell,int x,int y,int w,int h){
  int cw=source.getWidth()/4,ch=source.getHeight()/2,sx=cell%4*cw,sy=cell/4*ch;
  int left=sx+4,right=sx+cw-4;
  if(wanderer && (cell==3 || cell==4)) right=sx+cw/2-4;
  if(wanderer && (cell==0 || cell==1 || cell==2)) {left=sx+cw/6;right=sx+5*cw/6;}
  Graphics2D g=im.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
  g.drawImage(source,x*4,y*4,(x+w)*4,(y+h)*4,left,sy+4,right,sy+ch-4,null);g.dispose();
 }
 static void box(BufferedImage im,int u,int v,int w,int h,int d,int front,int back,int side){
  panel(im,side,u+d,v,w,d);panel(im,side,u+d+w,v,w,d);
  panel(im,side,u,v+d,d,h);panel(im,front,u+d,v+d,w,h);
  panel(im,side,u+d+w,v+d,d,h);panel(im,back,u+2*d+w,v+d,w,h);
 }
 static String face(int u,int v,int w,int h){return "{\"texture\":\"#t\",\"uv\":["+u/4.0+","+v/2.0+","+(u+w)/4.0+","+(v+h)/2.0+"]}";}
 static String cube(double x,double y,double z,int w,int h,int d,int u,int v){
  return "{\"from\":["+x+","+y+","+z+"],\"to\":["+(x+w)+","+(y+h)+","+(z+d)+"],\"faces\":{"
   +"\"north\":"+face(u+d,v+d,w,h)+",\"south\":"+face(u+2*d+w,v+d,w,h)
   +",\"east\":"+face(u,v+d,d,h)+",\"west\":"+face(u+d+w,v+d,d,h)
   +",\"up\":"+face(u+d,v,w,d)+",\"down\":"+face(u+d+w,v,w,d)+"}}";
 }
 public static void main(String[] args)throws Exception{
  wanderer=args.length==1 && args[0].equals("wanderer");
  String set=wanderer?"wanderer":"jade_sentinel";
  source=ImageIO.read(Path.of("art",wanderer?"wanderer":"jade-sentinel","material-sheet.png").toFile());
  BufferedImage outer=new BufferedImage(256,128,BufferedImage.TYPE_INT_ARGB);
  box(outer,0,0,8,8,8,5,6,6);
  box(outer,16,16,8,12,4,0,1,6);
  box(outer,40,16,4,12,4,2,2,2);
  // Boots occupy only the lower half of the leg UV region; knees remain independent.
  for(int x=0;x<16;x+=4)panel(outer,4,x,26,4,6);
  panel(outer,4,4,16,4,4);panel(outer,4,8,16,4,4);
  BufferedImage inner=new BufferedImage(256,128,BufferedImage.TYPE_INT_ARGB);
  box(inner,0,16,4,12,4,3,3,6);
  box(inner,16,16,8,12,4,0,1,6);
  // Waist layer only: avoid the leggings drawing over the entire chestplate.
  Graphics2D clear=inner.createGraphics();clear.setComposite(AlphaComposite.Clear);
  clear.fillRect(16*4,16*4,24*4,11*4);clear.dispose();
  png("textures/entity/equipment/humanoid/"+set+".png",outer);
  png("textures/entity/equipment/humanoid_leggings/"+set+".png",inner);
  // Item models bake from the item atlas. Equipment textures load separately.
  png("textures/item/"+set+"/outer.png",outer);
  png("textures/item/"+set+"/leggings.png",inner);
  write("equipment/"+set+".json","{\"layers\":{\"humanoid\":[{\"texture\":\"ascending:"+set+"\"}],\"humanoid_leggings\":[{\"texture\":\"ascending:"+set+"\"}]}}");
  for(String part:new String[]{"helmet","chestplate","leggings","boots"}){
   String elements=switch(part){
    case "helmet" -> cube(4,4,4,8,8,8,0,0);
    case "chestplate" -> cube(4,2,6,8,12,4,16,16)+","+cube(0,2,6,4,12,4,40,16)+","+cube(12,2,6,4,12,4,40,16);
    case "leggings" -> cube(3,2,6,4,12,4,0,16)+","+cube(9,2,6,4,12,4,0,16);
    default -> cube(3,2,6,4,6,4,0,22)+","+cube(9,2,6,4,6,4,0,22);
   };
   String texture=part.equals("leggings")?"leggings":"outer";
   write("models/item/"+set+"/"+part+".json","{\"textures\":{\"t\":\"ascending:item/"+set+"/"+texture+"\"},\"gui_light\":\"front\",\"display\":{\"gui\":{\"rotation\":[15,155,0],\"scale\":[0.85,0.85,0.85]},\"ground\":{\"scale\":[0.5,0.5,0.5]}},\"elements\":["+elements+"]}");
   write("items/"+set+"/"+part+".json","{\"model\":{\"type\":\"minecraft:model\",\"model\":\"ascending:item/"+set+"/"+part+"\"}}");
  }
  System.out.println(set+": two 256x128 equipment atlases, equipment definition, four textured inventory models.");
 }
}
