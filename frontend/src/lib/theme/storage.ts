/** Chaves de localStorage do tema, compartilhadas com o script inline anti-flash do layout. */
export const CHAVE_MODO = "go-tema"; // "claro" | "escuro" | ausente (usa o padrão da empresa)
export const CHAVE_APARENCIA = "go-aparencia"; // cache da aparência + variáveis já calculadas

/**
 * Executado no <head> antes da pintura: aplica a classe dark e as variáveis da marca a partir do
 * cache, evitando o "piscar" de tema/cor. Mantido mínimo e sem dependências.
 */
export const SCRIPT_TEMA_INICIAL = `(function(){try{
var a=JSON.parse(localStorage.getItem("${CHAVE_APARENCIA}")||"null");
var m=localStorage.getItem("${CHAVE_MODO}");
var padrao=a&&a.temaPadrao;
var escuro=m?m==="escuro":padrao==="ESCURO"||((!padrao||padrao==="SISTEMA")&&window.matchMedia("(prefers-color-scheme: dark)").matches);
var r=document.documentElement;if(escuro)r.classList.add("dark");
var v=a&&a.vars&&(escuro?a.vars.escuro:a.vars.claro);if(v){for(var k in v){r.style.setProperty(k,v[k]);}}
}catch(e){}})();`;
