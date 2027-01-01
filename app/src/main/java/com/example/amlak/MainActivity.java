package com.example.amlak;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    LinearLayout list,root;
    EditText search;

    String selected="همه املاک";
    double minPrice=0,maxPrice=Double.MAX_VALUE,minArea=0,maxArea=Double.MAX_VALUE;

    String[] cats;
    String[] icons;

    final int navy=0xFF111D30;
    final int gold=0xFFC7A35B;
    int cream=0xFF0D0D0D;
    int ink=0xFFE5BD67;
    int accent=0xFFC7A35B;

    static final int VOICE_SEARCH=77;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        if(!AccessControl.requireAccess(this)) return;
        build();
    }

    void build() {
        android.content.SharedPreferences prefs=getSharedPreferences("amlak_ui",0);

        boolean light=prefs.getBoolean("light",false);
        int theme=prefs.getInt("accent",0);
        cats=CategoryConfig.names(this);
        icons=CategoryConfig.icons(this);
        cream=light?0xFFF4F6FA:0xFF0D1420;
        ink=light?0xFF26364A:0xFFE5BD67;
        accent=theme==1?0xFF2878B8:(theme==2?0xFF2A9D75:0xFFC7A35B);

        root=new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(dp(14),dp(10),dp(14),dp(8));
        root.setBackgroundColor(cream);

        ScrollView page=new ScrollView(this);
        LinearLayout content=new LinearLayout(this);
        content.setOrientation(1);
        page.addView(content);

        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(12),dp(14),dp(12),dp(14));
        header.setBackground(round(navy,dp(18)));

        LinearLayout brand=new LinearLayout(this);
        brand.setOrientation(1);
        brand.addView(txt("RAMSAR CITY",25,0xFFE2B75E,true));
        brand.addView(txt("LUXURY REAL ESTATE",11,0xFFE0CDA5,false));

        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));

        Button settings=button("⋮",gold,Color.BLACK);
        settings.setTextSize(23);
        header.addView(settings);
        settings.setOnClickListener(v->showSettings(settings));

        content.addView(header);

        TextView welcome=txt("ملک مناسب خود را پیدا کنید",19,ink,true);
        welcome.setPadding(dp(3),dp(18),dp(3),dp(10));
        content.addView(welcome);

        content.addView(txt("دسته‌بندی املاک",17,ink,true));

        GridLayout grid=new GridLayout(this);
        grid.setColumnCount(prefs.getInt("columns",3));

        for(int i=0;i<cats.length;i++) {
            final String c=cats[i];

            LinearLayout tile=new LinearLayout(this);
            tile.setOrientation(1);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(4),dp(9),dp(4),dp(9));

            int tileColor=c.equals(selected)?accent:(light?0xFFFFFFFF:0xFF1D2938);
            int textColor=c.equals(selected)?Color.WHITE:ink;

            tile.setBackground(round(tileColor,dp(15)));
            tile.setElevation(dp(2));

            TextView categoryIcon=txt(icons[i],27,c.equals(selected)?Color.WHITE:accent,true);
            categoryIcon.setGravity(Gravity.CENTER);
            tile.addView(categoryIcon);
            TextView categoryName=txt(c,11,textColor,true);
            categoryName.setGravity(Gravity.CENTER);
            tile.addView(categoryName);

            GridLayout.LayoutParams gp=new GridLayout.LayoutParams();
            gp.width=0;
            gp.height=dp(78);
            gp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);
            gp.setMargins(dp(3),dp(4),dp(3),dp(4));

            grid.addView(tile,gp);

            tile.setOnClickListener(v->{
                selected=c;

                Intent in=new Intent(MainActivity.this,CategoryActivity.class);
                in.putExtra("type",c);
                startActivity(in);
            });
        }

        content.addView(grid);

        root.addView(page,new LinearLayout.LayoutParams(-1,0,1));

        addContact(root,"مهندس شیرزاد","09215464521");

        setContentView(root);

    }

    void startVoiceSearch() {
        Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"fa-IR");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,"fa-IR");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT,"نام ملک یا مکان موردنظر را بگویید");

        try {
            startActivityForResult(intent,VOICE_SEARCH);
        } catch(Exception e) {
            Toast.makeText(this,"تشخیص گفتار روی این دستگاه در دسترس نیست",Toast.LENGTH_LONG).show();
        }
    }

    void addContact(LinearLayout parent,String name,String phone) {
        TextView contact=txt("ارتباط با "+name+"  |  "+phone,13,accent,true);
        contact.setGravity(Gravity.CENTER);
        contact.setPadding(0,dp(5),0,dp(5));

        contact.setOnClickListener(v->{
            new android.app.AlertDialog.Builder(this)
                .setTitle("ارتباط با "+name)
                .setItems(new String[]{"تماس تلفنی","ارسال پیامک"},(d,w)->{
                    Intent in=new Intent(
                        w==0?Intent.ACTION_DIAL:Intent.ACTION_SENDTO,
                        Uri.parse((w==0?"tel:":"smsto:")+phone)
                    );
                    startActivity(in);
                })
                .setNegativeButton("بستن",null)
                .show();
        });

        parent.addView(contact);
    }

    void showSettings(View anchor) {
        PopupMenu menu=new PopupMenu(this,anchor);

        menu.getMenu().add("تنظیمات مدیر");
        menu.getMenu().add("انتقال با بلوتوث");
        menu.getMenu().add("اشتراک‌گذاری با ShareIt");
        menu.getMenu().add("حالت روشن");
        menu.getMenu().add("حالت تیره");
        menu.getMenu().add("رنگ طلایی");
        menu.getMenu().add("رنگ آبی");
        menu.getMenu().add("رنگ سبز");
        menu.getMenu().add("مدیریت دسته‌بندی و آیکون‌ها");
        menu.getMenu().add("چیدمان ۲ ستونه");
        menu.getMenu().add("چیدمان ۳ ستونه");
        menu.getMenu().add("چیدمان ۴ ستونه");
        menu.getMenu().add("بازنشانی تنظیمات");

        menu.setOnMenuItemClickListener(item->{
            String choice=item.getTitle().toString();

            android.content.SharedPreferences.Editor editor=
                getSharedPreferences("amlak_ui",0).edit();

            if(choice.equals("تنظیمات مدیر")) {
                AccessControl.showAdmin(this);
                return true;
            } else if(choice.equals("انتقال با بلوتوث")) {
                startActivity(new Intent(this,BluetoothTransferActivity.class));
                return true;
            } else if(choice.equals("اشتراک‌گذاری با ShareIt")) {
                try {
                    File pack=BluetoothTransferManager.createPackage(this,PropertyStorage.getProperties(this));
                    Uri uri=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".fileprovider",pack);
                    Intent share=new Intent(Intent.ACTION_SEND);
                    share.setType("application/zip");
                    share.putExtra(Intent.EXTRA_SUBJECT,"RAMSAR CITY - Property data");
                    share.putExtra(Intent.EXTRA_STREAM,uri);
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(share,"ارسال فایل کامل آگهی‌ها با ShareIt"));
                } catch(Exception e) {
                    Toast.makeText(this,"ساخت بسته انتقال ناموفق بود: "+e.getMessage(),Toast.LENGTH_LONG).show();
                }
                return true;
            } else if(choice.equals("حالت روشن")) {
                editor.putBoolean("light",true);
            } else if(choice.equals("حالت تیره")) {
                editor.putBoolean("light",false);
            } else if(choice.equals("رنگ طلایی")) {
                editor.putInt("accent",0);
            } else if(choice.equals("رنگ آبی")) {
                editor.putInt("accent",1);
            } else if(choice.equals("رنگ سبز")) {
                editor.putInt("accent",2);
            } else if(choice.equals("مدیریت دسته‌بندی و آیکون‌ها")) {
                showCategorySettings();
                return true;
            } else if(choice.equals("چیدمان ۲ ستونه")) {
                editor.putInt("columns",2);
            } else if(choice.equals("چیدمان ۳ ستونه")) {
                editor.putInt("columns",3);
            } else if(choice.equals("چیدمان ۴ ستونه")) {
                editor.putInt("columns",4);
            } else {
                editor.clear();
                CategoryConfig.reset(this);
            }

            editor.apply();
            build();
            return true;
        });

        menu.show();
    }

    void showCategorySettings() {
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(1); panel.setPadding(dp(16),dp(8),dp(16),dp(4));
        TextView info=txt("هر خط یک دسته‌بندی است. آیکون هر خط با همان شماره به دسته‌بندی متناظر می‌شود. ترتیب خطوط، ترتیب نمایش را تعیین می‌کند.",13,ink,false);
        panel.addView(info);
        EditText names=new EditText(this); names.setHint("نام دسته‌بندی‌ها، هرکدام در یک خط"); names.setMinLines(5); names.setGravity(Gravity.TOP|Gravity.RIGHT); names.setTextColor(ink); names.setText(android.text.TextUtils.join("\n",cats)); panel.addView(names);
        EditText symbols=new EditText(this); symbols.setHint("آیکون‌ها، هرکدام در یک خط (مثلاً 🏠)"); symbols.setMinLines(5); symbols.setGravity(Gravity.TOP|Gravity.RIGHT); symbols.setTextColor(ink); symbols.setText(android.text.TextUtils.join("\n",icons)); panel.addView(symbols);
        new android.app.AlertDialog.Builder(this).setTitle("شخصی‌سازی دسته‌بندی‌ها").setView(panel)
            .setPositiveButton("ذخیره و اعمال",(d,w)->{
                String[] oldNames=cats.clone();
                if(CategoryConfig.save(this,names.getText().toString(),symbols.getText().toString())){
                    String[] newNames=CategoryConfig.names(this);
                    // Rename existing records by matching their old/new category position.
                    org.json.JSONArray records=PropertyStorage.getProperties(this);
                    for(int x=0;x<records.length();x++){
                        org.json.JSONObject record=records.optJSONObject(x);
                        if(record==null)continue;
                        String oldType=record.optString("type","");
                        boolean stillExists=false;
                        for(int k=1;k<newNames.length;k++)if(newNames[k].equals(oldType)){stillExists=true;break;}
                        if(!stillExists){
                            for(int k=1;k<oldNames.length&&k<newNames.length;k++){
                                if(oldNames[k].equals(oldType)){try{record.put("type",newNames[k]);}catch(Exception ignored){}break;}
                            }
                        }
                    }
                    PropertyStorage.saveProperties(this,records);
                    selected="همه املاک";build();
                    Toast.makeText(this,"دسته‌بندی‌ها ذخیره شد و آگهی‌های قبلی نیز به نام جدید منتقل شدند.",Toast.LENGTH_LONG).show();
                }else Toast.makeText(this,"ردیف اول باید «همه املاک» باشد و برای هر دسته دقیقاً یک آیکون وارد کنید.",Toast.LENGTH_LONG).show();
            })
            .setNegativeButton("انصراف",null).show();
    }

    EditText number(String hint) {
        EditText e=new EditText(this);
        e.setSingleLine(true);
        e.setInputType(2);
        e.setHint(hint);
        return e;
    }

    TextView label(String s) {
        return txt(s,13,ink,true);
    }

    double parse(String s,double d) {
        try {
            return Double.parseDouble(s.replace(",","").trim());
        } catch(Exception e) {
            return d;
        }
    }

    void filterDialog() {
        LinearLayout box=new LinearLayout(this);
        box.setPadding(dp(18),dp(4),dp(18),dp(4));
        box.setOrientation(1);

        Spinner cat=new Spinner(this);
        cat.setAdapter(new ArrayAdapter<String>(
            this,android.R.layout.simple_spinner_dropdown_item,cats
        ));

        for(int i=0;i<cats.length;i++) {
            if(cats[i].equals(selected)) cat.setSelection(i);
        }

        box.addView(label("دسته‌بندی"));
        box.addView(cat);

        EditText p1=number("حداقل قیمت (تومان)");
        EditText p2=number("حداکثر قیمت (تومان)");
        EditText a1=number("حداقل متراژ (متر)");
        EditText a2=number("حداکثر متراژ (متر)");

        box.addView(p1);
        box.addView(p2);
        box.addView(a1);
        box.addView(a2);

        new android.app.AlertDialog.Builder(this)
            .setTitle("فیلتر حرفه‌ای آگهی‌ها")
            .setView(box)
            .setPositiveButton("اعمال فیلتر",(d,w)->{
                selected=String.valueOf(cat.getSelectedItem());
                minPrice=parse(p1.getText().toString(),0);
                maxPrice=parse(p2.getText().toString(),Double.MAX_VALUE);
                minArea=parse(a1.getText().toString(),0);
                maxArea=parse(a2.getText().toString(),Double.MAX_VALUE);
                render();
            })
            .setNegativeButton("انصراف",null)
            .show();
    }

    int dp(int x) {
        return (int)(x*getResources().getDisplayMetrics().density+.5f);
    }

    TextView txt(String s,int z,int c,boolean b) {
        TextView t=new TextView(this);
        t.setText(s);
        t.setTextSize(z);
        t.setTextColor(c);
        if(b)t.setTypeface(null,Typeface.BOLD);
        return t;
    }

    android.graphics.drawable.GradientDrawable round(int c,int r) {
        android.graphics.drawable.GradientDrawable d=
            new android.graphics.drawable.GradientDrawable();
        d.setColor(c);
        d.setCornerRadius(r);
        d.setStroke(dp(1),0xFFE8E1D4);
        return d;
    }

    Button button(String s,int bg,int fg) {
        Button b=new Button(this);
        b.setText(s);
        b.setTextSize(12);
        b.setTextColor(fg);
        b.setAllCaps(false);
        b.setBackground(round(bg,dp(13)));
        b.setPadding(dp(10),dp(7),dp(10),dp(7));
        b.setElevation(dp(2));
        return b;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if(list!=null)render();
    }

    @Override
    protected void onActivityResult(int req,int res,Intent data) {
        super.onActivityResult(req,res,data);

        if(req==VOICE_SEARCH) {
            if(res==RESULT_OK&&data!=null) {
                ArrayList<String> matches=data.getStringArrayListExtra(
                    RecognizerIntent.EXTRA_RESULTS
                );

                if(matches!=null&&!matches.isEmpty()&&search!=null) {
                    search.setText(matches.get(0));
                    search.setSelection(search.getText().length());
                }
            }
            return;
        }

        if(BackupManager.handle(this,req,res,data))return;
    }

    void render() {
        // آگهی‌ها در صفحه اصلی نمایش داده نمی‌شوند.
    }

}
