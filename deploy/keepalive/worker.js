// Cloudflare Worker que mantem a API e o Keycloak acordados no plano gratuito do Render
// (o Render desliga o servico depois de 15 minutos sem requisicao).
// Cron trigger: */10 * * * * (a cada 10 minutos).
// So pinga das 07h as 23h de Brasilia e ate a data da variavel ATE (AAAA-MM-DD), para nao
// gastar as 750 horas gratuitas do mes, que sao divididas entre todos os servicos do workspace.
const ALVOS = [
  'https://fincontrol-api-6mp0.onrender.com/q/openapi',
  'https://fincontrol-auth.onrender.com/realms/fincontrol',
];

function dentroDaJanela(agora, env) {
  const ate = env.ATE ? Date.parse(env.ATE + 'T23:59:59-03:00') : Infinity;
  if (agora.getTime() > ate) return false;
  const horaBrasilia = (agora.getUTCHours() + 21) % 24;
  return horaBrasilia >= 7 && horaBrasilia < 23;
}

async function acordar() {
  const resultados = await Promise.allSettled(ALVOS.map(async (url) => {
    const inicio = Date.now();
    const r = await fetch(url, { headers: { 'user-agent': 'fincontrol-keepalive' } });
    return url + ' ' + r.status + ' ' + (Date.now() - inicio) + 'ms';
  }));
  return resultados.map((r) => (r.status === 'fulfilled' ? r.value : 'erro ' + r.reason));
}

export default {
  async scheduled(event, env, ctx) {
    if (!dentroDaJanela(new Date(event.scheduledTime), env)) return;
    ctx.waitUntil(acordar().then((l) => console.log(l.join(' | '))));
  },
  // abrir a URL do worker no navegador acorda os dois servicos na hora
  async fetch(request, env) {
    const linhas = await acordar();
    return new Response(linhas.join('\n') + '\njanela ativa agora: ' + dentroDaJanela(new Date(), env) + '\n', {
      headers: { 'content-type': 'text/plain; charset=utf-8' },
    });
  },
};
