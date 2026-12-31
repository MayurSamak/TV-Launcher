package com.mytvhome.wallpaper;
import android.content.Context;import android.content.SharedPreferences;import android.graphics.Bitmap;import android.graphics.BitmapFactory;import android.os.Handler;import android.os.Looper;import android.widget.ImageView;
import java.io.InputStream;import java.util.*;
/** 30-minute wallpaper carousel. Time-slot based: survives restart, changes on wall-clock slot. */
public class WallpaperCarousel {
 public interface Listener{void onWallpaper(String name,int index,int total);}
 private final Context ctx;private final ImageView front,back;private final Handler h=new Handler(Looper.getMainLooper());
 private List<String> files=new ArrayList<>();private Listener listener;private boolean running;private int manualIndex=-1;private long manualSlot=-1;
 public WallpaperCarousel(Context c,ImageView front,ImageView back){ctx=c.getApplicationContext();this.front=front;this.back=back;loadList();
  // v1.7: manual wallpaper choice survives restart/theme change.
  // It was in-memory only, so recreate() reset it to the time slot.
  SharedPreferences sp=ctx.getSharedPreferences("wallpaper",0);
  manualSlot=sp.getLong("manual_slot",-1);
  String mp=sp.getString("manual_path","");
  if(mp!=null&&!mp.isEmpty())manualIndex=files.indexOf(mp);}
 public void setListener(Listener l){listener=l;}
 public long intervalMs(){return ctx.getSharedPreferences("wallpaper",0).getLong("interval_min",30)*60000L;}
 public void setIntervalMinutes(int m){ctx.getSharedPreferences("wallpaper",0).edit().putLong("interval_min",Math.max(1,m)).apply();schedule();}
 public boolean shuffle(){return ctx.getSharedPreferences("wallpaper",0).getBoolean("shuffle",true);}
 private void loadList(){try{String dir=prefer8k()?"wallpapers/8k":"wallpapers/4k";String[] a=ctx.getAssets().list(dir);if(a!=null)for(String s:a)if(s.toLowerCase().endsWith(".jpg"))files.add(dir+"/"+s);}catch(Exception ignored){}
  if(files.isEmpty())try{String[] a=ctx.getAssets().list("wallpapers/4k");if(a!=null)for(String s:a)if(s.endsWith(".jpg"))files.add("wallpapers/4k/"+s);}catch(Exception ignored){}
  Collections.sort(files);java.util.Set<String> hid=ctx.getSharedPreferences("wallpaper",0).getStringSet("hidden",new HashSet<>());files.removeAll(hid);
  // v2.1: the Add-picker image (custom_uri) is a real carousel entry,
  // shown/decoded like a built-in. Before it was saved and never used.
  String cu=ctx.getSharedPreferences("wallpaper",0).getString("custom_uri","");
  if(cu!=null&&cu.startsWith("content://"))files.add("custom:"+cu);
  // Never trap on an empty carousel (every built-in deleted in an
  // older build): restore the built-ins instead of a black home.
  if(files.isEmpty()&&!hid.isEmpty()){ctx.getSharedPreferences("wallpaper",0).edit().remove("hidden").apply();loadList();}}
 private boolean prefer8k(){return ctx.getSharedPreferences("wallpaper",0).getBoolean("prefer_8k",true);}
 public int currentIndex(){if(files.isEmpty())return -1;long slot=System.currentTimeMillis()/intervalMs();if(manualIndex>=0&&manualSlot==slot)return manualIndex;int i=(int)(slot%files.size());if(shuffle())i=(int)((slot*7+3)%files.size());return i;}
 public java.util.List<String> files(){return new ArrayList<>(files);}
 public void select(int i){if(i<0||i>=files.size())return;manualSlot=System.currentTimeMillis()/intervalMs();manualIndex=i;persistManual();show(i,true);}
 public void reload(){String mp=ctx.getSharedPreferences("wallpaper",0).getString("manual_path","");
  files.clear();loadList();manualIndex=mp==null?-1:files.indexOf(mp);
  if(manualIndex<0)ctx.getSharedPreferences("wallpaper",0).edit().remove("manual_path").remove("manual_slot").apply();
  show(currentIndex(),true);}
 public void start(){running=true;show(currentIndex(),false);schedule();}
 // v2.1 leak fix: stop() cancels any in-flight decode (generation
 // bump makes its result recycle itself) and running animations,
 // not just the schedule callbacks.
 public void stop(){running=false;generation++;h.removeCallbacksAndMessages(null);
  try{front.animate().cancel();back.animate().cancel();}catch(Exception ignored){}}
 public void next(){if(files.isEmpty())return;manualSlot=System.currentTimeMillis()/intervalMs();manualIndex=(currentIndex()+1)%files.size();persistManual();show(manualIndex,true);}
 private void schedule(){h.removeCallbacksAndMessages(null);if(!running)return;long now=System.currentTimeMillis();long wait=intervalMs()-(now%intervalMs())+500;h.postDelayed(()->{show(currentIndex(),true);schedule();},wait);}
 private void persistManual(){if(manualIndex<0||manualIndex>=files.size())return;
  ctx.getSharedPreferences("wallpaper",0).edit().putLong("manual_slot",manualSlot).putString("manual_path",files.get(manualIndex)).apply();}
 // Built-in asset, or the user's picked image via its persisted
 // content URI (read permission taken when it was picked).
 private InputStream openWallpaper(String path)throws Exception{
  if(path.startsWith("custom:"))return ctx.getContentResolver()
   .openInputStream(android.net.Uri.parse(path.substring(7)));
  return ctx.getAssets().open(path);}
 private String shownPath;
 private Bitmap shownBitmap;
 private int generation;
 private boolean backIsShown;
 // FULL-SCREEN NEAT FIT (MAYUR 2026-12-23): wallpaper was showing
 // half/corrupted. Root causes fixed here:
 //  1) decode was density-scaled (inScaled default) + width-only
 //     sampling, so bitmap size/aspect did not match the screen;
 //  2) old bitmap was recycled in the same frame it was swapped
 //     out, while the hardware renderer could still be drawing it;
 //  3) overlapping crossfades could swap/recycle each other's
 //     bitmaps. Now: exact screen-size centre-crop bitmap,
 //     generation guard, role swap (no copy), delayed recycle
 //     only after the bitmap is detached from both views.
 private void show(int idx,boolean fade){if(idx<0||idx>=files.size())return;String path=files.get(idx);
  if(path.equals(shownPath)&&shownBitmap!=null&&!shownBitmap.isRecycled())return;
  final int gen=++generation;
  new Thread(()->{try{
   // Real TV resolution (not logical dp): 1080p TV -> 1920x1080,
   // 4K TV -> up to 3840x2160 when RAM allows, capped lower on
   // low-end so decode stays smooth. Never above native screen.
   android.graphics.Point size=new android.graphics.Point();
   android.view.WindowManager wm=(android.view.WindowManager)ctx.getSystemService(Context.WINDOW_SERVICE);
   if(wm!=null)wm.getDefaultDisplay().getRealSize(size);
   if(size.x<=0){android.util.DisplayMetrics dm=ctx.getResources().getDisplayMetrics();size.set(dm.widthPixels,dm.heightPixels);}
   android.app.ActivityManager am=(android.app.ActivityManager)ctx.getSystemService(Context.ACTIVITY_SERVICE);
   int memMb=am!=null?am.getMemoryClass():128;
   int capW=memMb>=384?3840:(memMb>=192?2560:1920);
   int targetW=Math.min(size.x,capW);
   int targetH=Math.max(1,(int)Math.round((double)targetW*size.y/size.x));
   BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;bounds.inScaled=false;
   try(InputStream in=openWallpaper(path)){if(in==null)return;BitmapFactory.decodeStream(in,null,bounds);}
   if(bounds.outWidth<=0||bounds.outHeight<=0)return;
   int sample=1;while(bounds.outWidth/(sample*2)>=targetW&&bounds.outHeight/(sample*2)>=targetH)sample*=2;
   BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=sample;o.inScaled=false;
   o.inPreferredConfig=memMb>=192?Bitmap.Config.ARGB_8888:Bitmap.Config.RGB_565;
   Bitmap decoded;try(InputStream in=openWallpaper(path)){if(in==null)return;decoded=BitmapFactory.decodeStream(in,null,o);}
   if(decoded==null)return;
   // Exact centre-crop to screen aspect, then scale to exact
   // screen pixels: fills every edge, no stretch, no bars,
   // no half image, sharp at native resolution.
   float scale=Math.max((float)targetW/decoded.getWidth(),(float)targetH/decoded.getHeight());
   int cropW=Math.min(decoded.getWidth(),Math.round(targetW/scale));
   int cropH=Math.min(decoded.getHeight(),Math.round(targetH/scale));
   int cropX=Math.max(0,(decoded.getWidth()-cropW)/2);
   int cropY=Math.max(0,(decoded.getHeight()-cropH)/2);
   Bitmap cropped=Bitmap.createBitmap(decoded,cropX,cropY,cropW,cropH);
   Bitmap b=Bitmap.createScaledBitmap(cropped,targetW,targetH,true);
   if(cropped!=decoded&&cropped!=b)cropped.recycle();
   if(decoded!=b)decoded.recycle();
   h.post(()->{
    if(gen!=generation){if(b!=shownBitmap)b.recycle();return;} // stale decode
    Bitmap old=shownBitmap;shownPath=path;shownBitmap=b;
    front.animate().cancel();back.animate().cancel();
    // Alternate views: incoming fades in ON TOP of the shown one.
    final ImageView incoming=backIsShown?front:back;
    final ImageView outgoing=backIsShown?back:front;
    // Incoming above outgoing but BELOW scrim/content:
    // re-insert at wallpaper layer index, never bringToFront
    // (that would cover the whole UI with wallpaper).
    android.view.ViewParent parent=incoming.getParent();
    if(parent instanceof android.view.ViewGroup){android.view.ViewGroup vg=(android.view.ViewGroup)parent;
     android.view.ViewGroup.LayoutParams lp=incoming.getLayoutParams();
     vg.removeView(incoming);vg.addView(incoming,Math.min(3,vg.getChildCount()),lp);}
    incoming.setImageBitmap(b);incoming.setAlpha(fade?0f:1f);
    incoming.animate().alpha(1f).setDuration(fade?500:0).withEndAction(()->{
     if(gen!=generation)return;
     backIsShown=!backIsShown;
     // Outgoing cleared first, recycled only after a delay so
     // no in-flight draw can touch a recycled bitmap.
     outgoing.setImageBitmap(null);outgoing.setAlpha(0f);
     if(old!=null&&old!=b)h.postDelayed(()->{if(old!=shownBitmap&&!old.isRecycled())old.recycle();},1000);
    }).start();
    if(listener!=null)listener.onWallpaper(path,idx,files.size());
   });}catch(Throwable ignored){}}).start();}
}
