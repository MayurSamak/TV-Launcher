package com.mytvhome.wallpaper;
import android.content.Context;import android.content.SharedPreferences;import android.graphics.Bitmap;import android.graphics.BitmapFactory;import android.os.Handler;import android.os.Looper;import android.widget.ImageView;
import java.io.InputStream;import java.util.*;
/** 30-minute wallpaper carousel. Time-slot based: survives restart, changes on wall-clock slot. */
public class WallpaperCarousel {
 public interface Listener{void onWallpaper(String name,int index,int total);}
 private final Context ctx;private final ImageView front,back;private final Handler h=new Handler(Looper.getMainLooper());
 private List<String> files=new ArrayList<>();private Listener listener;private boolean running;private int manualIndex=-1;private long manualSlot=-1;
 public WallpaperCarousel(Context c,ImageView front,ImageView back){ctx=c.getApplicationContext();this.front=front;this.back=back;loadList();}
 public void setListener(Listener l){listener=l;}
 public long intervalMs(){return ctx.getSharedPreferences("wallpaper",0).getLong("interval_min",30)*60000L;}
 public void setIntervalMinutes(int m){ctx.getSharedPreferences("wallpaper",0).edit().putLong("interval_min",Math.max(1,m)).apply();schedule();}
 public boolean shuffle(){return ctx.getSharedPreferences("wallpaper",0).getBoolean("shuffle",true);}
 private void loadList(){try{String dir=prefer8k()?"wallpapers/8k":"wallpapers/4k";String[] a=ctx.getAssets().list(dir);if(a!=null)for(String s:a)if(s.toLowerCase().endsWith(".jpg"))files.add(dir+"/"+s);}catch(Exception ignored){}
  if(files.isEmpty())try{String[] a=ctx.getAssets().list("wallpapers/4k");if(a!=null)for(String s:a)if(s.endsWith(".jpg"))files.add("wallpapers/4k/"+s);}catch(Exception ignored){}
  Collections.sort(files);java.util.Set<String> hid=ctx.getSharedPreferences("wallpaper",0).getStringSet("hidden",new HashSet<>());files.removeAll(hid);}
 private boolean prefer8k(){return ctx.getSharedPreferences("wallpaper",0).getBoolean("prefer_8k",true);}
 public int currentIndex(){if(files.isEmpty())return -1;long slot=System.currentTimeMillis()/intervalMs();if(manualIndex>=0&&manualSlot==slot)return manualIndex;int i=(int)(slot%files.size());if(shuffle())i=(int)((slot*7+3)%files.size());return i;}
 public java.util.List<String> files(){return new ArrayList<>(files);}
 public void select(int i){if(i<0||i>=files.size())return;manualSlot=System.currentTimeMillis()/intervalMs();manualIndex=i;show(i,true);}
 public void reload(){files.clear();loadList();show(currentIndex(),true);}
 public void start(){running=true;show(currentIndex(),false);schedule();}
 public void stop(){running=false;h.removeCallbacksAndMessages(null);}
 public void next(){if(files.isEmpty())return;manualSlot=System.currentTimeMillis()/intervalMs();manualIndex=(currentIndex()+1)%files.size();show(manualIndex,true);}
 private void schedule(){h.removeCallbacksAndMessages(null);if(!running)return;long now=System.currentTimeMillis();long wait=intervalMs()-(now%intervalMs())+500;h.postDelayed(()->{show(currentIndex(),true);schedule();},wait);}
 private void show(int idx,boolean fade){if(idx<0||idx>=files.size())return;String path=files.get(idx);
  new Thread(()->{try(InputStream in=ctx.getAssets().open(path)){BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=prefer8k()?2:1;Bitmap b=BitmapFactory.decodeStream(in,null,o);
   h.post(()->{if(b==null)return;back.setImageBitmap(b);back.setAlpha(0f);back.animate().alpha(1f).setDuration(fade?1200:0).withEndAction(()->{front.setImageBitmap(b);back.setAlpha(0f);}).start();
   if(listener!=null)listener.onWallpaper(path,idx,files.size());});}catch(Exception ignored){}}).start();}
}
