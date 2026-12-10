package com.campolimpo.passagem;

import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import androidx.core.content.FileProvider;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** Envia a imagem da passagem direto para o WhatsApp e salva na galeria. */
@CapacitorPlugin(name = "Passagem")
public class PassagemPlugin extends Plugin {

    private byte[] bytes(PluginCall call) {
        return Base64.decode(call.getString("data", ""), Base64.DEFAULT);
    }

    @PluginMethod
    public void whatsapp(PluginCall call) {
        try {
            String nome = call.getString("name", "passagem.png");
            File dir = new File(getContext().getCacheDir(), "imagens");
            dir.mkdirs();
            File f = new File(dir, nome);
            try (FileOutputStream o = new FileOutputStream(f)) { o.write(bytes(call)); }
            Uri uri = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", f);

            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("image/png");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            boolean foi = false;
            for (String pkg : new String[] { "com.whatsapp", "com.whatsapp.w4b" }) {
                try {
                    Intent w = new Intent(i);
                    w.setPackage(pkg);
                    getActivity().startActivity(w);
                    foi = true;
                    break;
                } catch (ActivityNotFoundException e) { /* tenta o proximo */ }
            }
            if (!foi) getActivity().startActivity(Intent.createChooser(i, "Enviar passagem"));
            JSObject r = new JSObject();
            r.put("whatsapp", foi);
            call.resolve(r);
        } catch (Exception e) {
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void galeria(PluginCall call) {
        try {
            String nome = call.getString("name", "passagem.png");
            byte[] b = bytes(call);
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = getContext().getContentResolver();
                ContentValues v = new ContentValues();
                v.put(MediaStore.Images.Media.DISPLAY_NAME, nome);
                v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Passagem de Turno");
                Uri u = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                if (u == null) throw new Exception("nao consegui criar a imagem na galeria");
                try (OutputStream o = cr.openOutputStream(u)) { o.write(b); }
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Passagem de Turno");
                dir.mkdirs();
                File f = new File(dir, nome);
                try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); }
                MediaScannerConnection.scanFile(getContext(), new String[] { f.getAbsolutePath() }, null, null);
            }
            call.resolve();
        } catch (Exception e) {
            call.reject(e.getMessage());
        }
    }

    /** Abre o Gmail já pronto: para quem, assunto, texto e o Excel anexado. */
    @PluginMethod
    public void email(PluginCall call) {
        try {
            String nome = call.getString("name", "passagem.xlsx");
            String mime = call.getString("mime", "application/octet-stream");
            File dir = new File(getContext().getCacheDir(), "imagens");
            dir.mkdirs();
            File f = new File(dir, nome);
            try (FileOutputStream o = new FileOutputStream(f)) { o.write(bytes(call)); }
            Uri uri = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", f);

            String[] para = new String[0];
            com.getcapacitor.JSArray lista = call.getArray("to");
            if (lista != null) {
                para = new String[lista.length()];
                for (int k = 0; k < lista.length(); k++) para[k] = lista.getString(k);
            }
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(mime);
            i.putExtra(Intent.EXTRA_EMAIL, para);
            i.putExtra(Intent.EXTRA_SUBJECT, call.getString("subject", ""));
            i.putExtra(Intent.EXTRA_TEXT, call.getString("body", ""));
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                Intent g = new Intent(i);
                g.setPackage("com.google.android.gm");      // Gmail
                getActivity().startActivity(g);
            } catch (ActivityNotFoundException e) {
                getActivity().startActivity(Intent.createChooser(i, "Enviar por e-mail"));
            }
            call.resolve();
        } catch (Exception e) {
            call.reject(e.getMessage());
        }
    }
}
