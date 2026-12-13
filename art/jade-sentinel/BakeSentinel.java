import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Maps original generated garment panels onto Minecraft's real equipment UV layout. */
public class BakeSentinel {
 static Path root=Path.of("resourcepack/pack/assets/ascending");
 static BufferedImage source;
 static String set;
 static void write(String file,String data)throws Exception{Path p=root.resolve(file);Files.createDirectories(p.getParent());Files.writeString(p,data+"\n");}
 static void png(String file,BufferedImage im)throws Exception{Path p=root.resolve(file);Files.createDirectories(p.getParent());ImageIO.write(im,"PNG",p.toFile());}
 static void panel(BufferedImage im,int cell,int x,int y,int w,int h){
  int cw=source.getWidth()/4,ch=source.getHeight()/2,sx=cell%4*cw,sy=cell/4*ch;
  int left=sx+4,right=sx+cw-4;
  if(set.equals("wanderer") && (cell==3 || cell==4)) right=sx+cw/2-4;
  if(set.equals("wanderer") && (cell==0 || cell==1 || cell==2)) {left=sx+cw/6;right=sx+5*cw/6;}
  if(set.equals("divine_ascendant") && cell==2) {left=sx+cw/14;right=sx+cw*5/13;}
  if(set.equals("divine_ascendant") && cell==4) {left=sx+cw/4;right=sx+cw*3/4;}
  Graphics2D g=im.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
  g.drawImage(source,x*4,y*4,(x+w)*4,(y+h)*4,left,sy+4,right,sy+ch-4,null);g.dispose();
  if(cell==5) trimHelmetBackdrop(im,x*4,y*4,w*4,h*4);
 }
 /** Remove only side-connected backdrop in the front-panel crop; preserve the visor interior. */
 static void trimHelmetBackdrop(BufferedImage image,int x,int y,int width,int height){
  int backdrop=image.getRGB(x,y);
  boolean[][] seen=new boolean[height][width];
  java.util.ArrayDeque<Integer> edge=new java.util.ArrayDeque<>();
  for(int row=0;row<height;row++){
   edge.add(row*width);
   edge.add(row*width+width-1);
  }
  while(!edge.isEmpty()){
   int index=edge.remove(), row=index/width, col=index%width;
   if(seen[row][col]) continue;
   seen[row][col]=true;
   int pixel=image.getRGB(x+col,y+row), difference=0;
   for(int shift:new int[]{0,8,16})
    difference+=Math.abs(((pixel>>shift)&255)-((backdrop>>shift)&255));
   if(difference>26) continue;
   image.setRGB(x+col,y+row,0);
   if(col>0) edge.add(index-1);
   if(col<width-1) edge.add(index+1);
   if(row>0) edge.add(index-width);
   if(row<height-1) edge.add(index+width);
  }
 }
 static void box(BufferedImage im,int u,int v,int w,int h,int d,int front,int back,int side){
  panel(im,side,u+d,v,w,d);panel(im,side,u+d+w,v,w,d);
  panel(im,side,u,v+d,d,h);panel(im,front,u+d,v+d,w,h);
  panel(im,side,u+d+w,v+d,d,h);panel(im,back,u+2*d+w,v+d,w,h);
 }
 static String face(int u,int v,int w,int h){return "{\"texture\":\"#t\",\"uv\":["+u/4.0+","+v/2.0+","+(u+w)/4.0+","+(v+h)/2.0+"]}";}
 static String cube(double x,double y,double z,int w,int h,int d,int u,int v){
  return uvBox(x,y,z,w,h,d,w,h,d,u,v);
 }
 static String uvBox(double x,double y,double z,double width,double height,double depth,int w,int h,int d,int u,int v){
  return "{\"from\":["+x+","+y+","+z+"],\"to\":["+(x+width)+","+(y+height)+","+(z+depth)+"],\"faces\":{"
   +"\"north\":"+face(u+d,v+d,w,h)+",\"south\":"+face(u+2*d+w,v+d,w,h)
   +",\"east\":"+face(u,v+d,d,h)+",\"west\":"+face(u+d+w,v+d,d,h)
   +",\"up\":"+face(u+d,v,w,d)+",\"down\":"+face(u+d+w,v,w,d)+"}}";
 }
 static String angledPlate(double x,double y,double z,double w,double h,double d,double angle,String texture){
  String faces=String.join(",",java.util.List.of("north","south","east","west","up","down")
      .stream().map(side -> "\""+side+"\":"+texture).toList());
  return "{\"from\":["+x+","+y+","+z+"],\"to\":["+(x+w)+","+(y+h)+","+(z+d)
      +"],\"rotation\":{\"origin\":["+(x+w/2)+","+y+","+(z+d/2)+"],\"axis\":\"z\",\"angle\":"+angle
      +"},\"faces\":{"+faces+"}}";
 }
 static String divineHelmet(){
  String opal="{\"texture\":\"#crown\",\"uv\":[0,0,8,16]}";
  String electrum="{\"texture\":\"#crown\",\"uv\":[8,0,12,16]}";
  String star="{\"texture\":\"#crown\",\"uv\":[12,0,16,16]}";
  return String.join(",",
    uvBox(1,1,1,14,14,14,8,8,8,0,0),
    angledPlate(6.1,13,0.5,3.8,4.5,1.6,0,electrum),
    angledPlate(6.8,15,0,2.4,2.4,1,45,star),
    angledPlate(0,9,1,2,7.5,3,22.5,opal),
    angledPlate(14,9,1,2,7.5,3,-22.5,opal),
    angledPlate(-0.3,11,3,1.3,7.2,1.1,22.5,electrum),
    angledPlate(15,11,3,1.3,7.2,1.1,-22.5,electrum),
    angledPlate(2.4,12,1.4,1.1,4.5,1.6,22.5,electrum),
    angledPlate(12.5,12,1.4,1.1,4.5,1.6,-22.5,electrum));
 }
 static void bakeCrownLight() throws Exception{
  int[] blue={0x9a9cf5,0xb9c8ff,0xe0eaff,0xb9c8ff};
  BufferedImage frames=new BufferedImage(16,16*blue.length,BufferedImage.TYPE_INT_ARGB);
  for(int frame=0;frame<blue.length;frame++) {
   for(int y=0;y<16;y++) for(int x=0;x<16;x++){
    int color=x<8 ? (x<2?0xe7dbdf:x<5?0xbeafd9:0x8176b6)
        : x<12 ? (x==8?0xffefbc:x<11?0xdcb582:0x88645b)
        : x==12?0x696bb7:blue[frame];
    frames.setRGB(x,frame*16+y,0xff000000|color);
   }
  }
  String path="textures/item/divine_ascendant/crown.png";
  png(path,frames);
  write(path+".mcmeta","{\"animation\":{\"frametime\":8,\"interpolate\":true}}");
 }
 public static void main(String[] args)throws Exception{
  set=args.length==0?"jade_sentinel":args[0];
  if(!java.util.Set.of("jade_sentinel","wanderer","divine_ascendant").contains(set))
   throw new IllegalArgumentException("Expected jade_sentinel, wanderer or divine_ascendant");
  boolean divine=set.equals("divine_ascendant");
  source=ImageIO.read(Path.of("art",set.replace('_','-'),"material-sheet.png").toFile());
  if(divine) bakeCrownLight();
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
    case "helmet" -> divine?divineHelmet():cube(4,4,4,8,8,8,0,0);
    case "chestplate" -> cube(4,2,6,8,12,4,16,16)+","+cube(0,2,6,4,12,4,40,16)+","+cube(12,2,6,4,12,4,40,16);
    case "leggings" -> cube(3,2,6,4,12,4,0,16)+","+cube(9,2,6,4,12,4,0,16);
    default -> cube(3,2,6,4,6,4,0,22)+","+cube(9,2,6,4,6,4,0,22);
   };
   String texture=part.equals("leggings")?"leggings":"outer";
   boolean crown=divine && part.equals("helmet");
   String gui=crown?"\"translation\":[0,-1,0],\"scale\":[0.69,0.69,0.69]":"\"scale\":[0.85,0.85,0.85]";
   String crownTexture=crown?",\"crown\":\"ascending:item/divine_ascendant/crown\"":"";
   write("models/item/"+set+"/"+part+".json","{\"textures\":{\"t\":\"ascending:item/"+set+"/"+texture+"\",\"particle\":\"#t\""+crownTexture+"},\"gui_light\":\"front\",\"display\":{\"gui\":{\"rotation\":[15,155,0],"+gui+"},\"ground\":{\"scale\":[0.5,0.5,0.5]}},\"elements\":["+elements+"]}");
   write("items/"+set+"/"+part+".json","{\"model\":{\"type\":\"minecraft:model\",\"model\":\"ascending:item/"+set+"/"+part+"\"}}");
  }
  System.out.println(set+": two 256x128 equipment atlases, equipment definition, four textured inventory models.");
 }
}
