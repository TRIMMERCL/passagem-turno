// Monta o projeto Android do app Passagem de Turno. Rode:  node montar.js
const {execSync}=require('child_process');const fs=require('fs');const path=require('path');
const R=__dirname;
const run=c=>{console.log('\n> '+c);execSync(c,{cwd:R,stdio:'inherit',shell:true})};
const cp=(a,b)=>{fs.mkdirSync(path.dirname(b),{recursive:true});fs.copyFileSync(a,b)};

run('npm install');
if(!fs.existsSync(path.join(R,'android')))run('npx cap add android');

// icones
const res=path.join(R,'recursos'),dst=path.join(R,'android/app/src/main/res');
fs.readdirSync(res).forEach(d=>fs.readdirSync(path.join(res,d)).forEach(f=>cp(path.join(res,d,f),path.join(dst,d,f))));
const bgc=path.join(dst,'values/ic_launcher_background.xml');
if(fs.existsSync(bgc))fs.writeFileSync(bgc,'<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <color name="ic_launcher_background">#FFFFFF</color>\n</resources>\n');

// versao (sobe a cada build para instalar por cima)
const gp=path.join(R,'android/app/build.gradle');
let g=fs.readFileSync(gp,'utf8');
g=g.replace(/versionCode\s+\d+/,'versionCode '+(process.env.VERSION_CODE||100)).replace(/versionName\s+"[^"]*"/,'versionName "1.'+(process.env.VERSION_CODE||100)+'"');
fs.writeFileSync(gp,g);

// plugin proprio: WhatsApp direto e salvar na galeria
const pkgDir=path.join(R,'android/app/src/main/java/com/campolimpo/passagem');
cp(path.join(R,'nativo/PassagemPlugin.java'),path.join(pkgDir,'PassagemPlugin.java'));
fs.writeFileSync(path.join(pkgDir,'MainActivity.java'),`package com.campolimpo.passagem;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(PassagemPlugin.class);
        super.onCreate(savedInstanceState);
        // ignora o tamanho de letra das Configuracoes do Android (a folha tem que sair igual ao Excel)
        try { getBridge().getWebView().getSettings().setTextZoom(100); } catch (Exception e) {}
    }
}
`);

// chave do GitHub de dados: vem de segredo/token.txt (arquivo que NÃO vai para o GitHub)
const tk=path.join(R,'segredo/token.txt');
fs.writeFileSync(path.join(R,'www/segredo.js'), fs.existsSync(tk) ? 'window.PASSAGEM_TOKEN='+JSON.stringify(fs.readFileSync(tk,'utf8').trim())+';\n' : '');

run('npx cap sync android');
