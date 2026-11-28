package com.stylexclothing.admin;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.*;
import android.widget.*;

public class MainActivity extends Activity {
    private static final String BASE = "https://www.stylexclothingbd.com/";
    private static final int PICK = 41;
    private WebView web;
    private ProgressBar progress;
    private ValueCallback<Uri[]> files;
    private String home = "cms-admin.php";
    private boolean trusted(Uri uri) {
        if (uri == null || !"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null || (uri.getPort() != -1 && uri.getPort() != 443)) return false;
        String host = uri.getHost();
        return "stylexclothingbd.com".equalsIgnoreCase(host) || "www.stylexclothingbd.com".equalsIgnoreCase(host);
    }
    private int dp(int n) { return (int)(getResources().getDisplayMetrics().density*n+.5f); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.WHITE);
        root.setOnApplyWindowInsetsListener((v, insets) -> { if (android.os.Build.VERSION.SDK_INT >= 35) { android.graphics.Insets s = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()); v.setPadding(s.left,s.top,s.right,s.bottom); } return insets; });
        if(android.os.Build.VERSION.SDK_INT < 35) root.setOnApplyWindowInsetsListener(null);
        TextView title = new TextView(this); title.setText("Stylex Web Admin"); title.setTextColor(Color.WHITE); title.setTextSize(18); title.setPadding(dp(16),dp(12),dp(16),dp(12)); title.setBackgroundColor(Color.rgb(23,43,61)); root.addView(title);
        HorizontalScrollView scroll = new HorizontalScrollView(this); scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout nav = new LinearLayout(this); scroll.addView(nav); root.addView(scroll);
        add(nav,"Studio",()->go(home)); add(nav,"Home editor",()->go("cms-admin.php?tab=content&group=home")); add(nav,"Pages",()->go("cms-admin.php?tab=pages")); add(nav,"Design",()->go("cms-admin.php?tab=theme")); add(nav,"Layout",()->go("cms-admin.php?tab=layout")); add(nav,"Motion",()->go("cms-admin.php?tab=motion")); add(nav,"Business",()->go("admin.php")); add(nav,"Products",()->go("admin.php#products")); add(nav,"Inquiries",()->go("admin.php#inquiries")); add(nav,"Orders",()->go("orders.php")); add(nav,"History",()->go("cms-admin.php?tab=history")); add(nav,"Preview",()->go("index.php?preview=draft")); add(nav,"Live site",()->go("index.php")); add(nav,"Back",()->{if(web.canGoBack()) web.goBack();}); add(nav,"Reload",()->new AlertDialog.Builder(this).setMessage("Reload? Unsaved edits may be lost.").setNegativeButton("Cancel",null).setPositiveButton("Reload",(d,w)->web.reload()).show());
        progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal); root.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
        web = new WebView(this); root.addView(web,new LinearLayout.LayoutParams(-1,0,1)); setContentView(root);
        WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(false); s.setAllowContentAccess(true); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setSupportMultipleWindows(false); s.setJavaScriptCanOpenWindowsAutomatically(false); s.setCacheMode(WebSettings.LOAD_NO_CACHE); s.setSaveFormData(false);
        CookieManager.getInstance().setAcceptCookie(true); CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req){
                Uri uri=req.getUrl(); if(trusted(uri)) return false;
                if(req.isForMainFrame() && req.hasGesture() && "https".equalsIgnoreCase(uri.getScheme())) new AlertDialog.Builder(MainActivity.this).setMessage("Open this external site in your browser?\n"+uri.getHost()).setNegativeButton("Cancel",null).setPositiveButton("Open",(d,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW,uri));}catch(ActivityNotFoundException ex){notice("No browser available.");}}).show();
                return true;
            }
            @Override public void onReceivedSslError(WebView view,SslErrorHandler handler,android.net.http.SslError error){handler.cancel();notice("Secure connection failed. Check the website SSL certificate.");}
            @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error){if(request.isForMainFrame()) notice("Cannot open website. Check internet or hosting and use Reload.");}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView view,int value){progress.setProgress(value);progress.setVisibility(value==100?View.GONE:View.VISIBLE);}
            @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,FileChooserParams params){
                if(!trusted(Uri.parse(view.getUrl()==null?"":view.getUrl()))){callback.onReceiveValue(null);return true;}
                if(files!=null) files.onReceiveValue(null); files=callback;
                Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType("*/*");
                String[] accept=params.getAcceptTypes(); java.util.ArrayList<String> types=new java.util.ArrayList<>(); if(accept!=null) for(String a:accept) for(String t:a.split(",")) if(t.trim().startsWith("image/")||t.trim().startsWith("video/")) types.add(t.trim());
                if(types.isEmpty()){types.add("image/*");types.add("video/mp4");} pick.putExtra(Intent.EXTRA_MIME_TYPES,types.toArray(new String[0]));pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,params.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);
                try {startActivityForResult(pick,PICK);}catch(ActivityNotFoundException ex){files.onReceiveValue(null);files=null;notice("No file picker available.");}return true;
            }
        });
        web.setDownloadListener((url,ua,disposition,mime,length)->{
            Uri uri=Uri.parse(url); if(!trusted(uri)||!"/admin.php".equals(uri.getPath())||!"inquiries".equals(uri.getQueryParameter("export"))){notice("This download is not supported in the app.");return;}
            new AlertDialog.Builder(this).setMessage("Open the secure website in your browser to export buyer inquiries? You may need to sign in again.").setNegativeButton("Cancel",null).setPositiveButton("Open",(d,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(BASE+"admin.php#inquiries")));}catch(ActivityNotFoundException ex){notice("No browser available.");}}).show();
        });
        if(state==null||web.restoreState(state)==null)go(home);
    }
    private void add(LinearLayout row,String name,Runnable fn){Button b=new Button(this,null,android.R.attr.borderlessButtonStyle);b.setText(name);b.setAllCaps(false);b.setTextColor(Color.rgb(23,43,61));b.setOnClickListener(v->fn.run());row.addView(b);}
    private void go(String path){web.loadUrl(BASE+path);}
    private void notice(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PICK&&files!=null){Uri[] out=null;if(result==RESULT_OK&&data!=null){if(data.getClipData()!=null){out=new Uri[data.getClipData().getItemCount()];for(int i=0;i<out.length;i++)out[i]=data.getClipData().getItemAt(i).getUri();}else if(data.getData()!=null)out=new Uri[]{data.getData()};if(out!=null)for(Uri uri:out)if(!"content".equals(uri.getScheme())){out=null;break;}}files.onReceiveValue(out);files=null;}}
    @Override protected void onSaveInstanceState(Bundle state){web.saveState(state);super.onSaveInstanceState(state);}
    @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
    @Override protected void onDestroy(){if(files!=null){files.onReceiveValue(null);files=null;}if(web!=null)web.destroy();super.onDestroy();}
}
