package com.example.projetorevisao.server.routes

import com.example.projetorevisao.server.repository.AuthRepository
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post

/**
 * Páginas públicas exigidas pela Play Store: política de privacidade, termos de uso e exclusão de conta.
 * Os textos ficam em resources/legal (um .html por página); aqui só entra o layout comum.
 */
fun Route.legalRoutes(authRepository: AuthRepository) {
    get("/") { call.respondPage("Início", HOME) }
    // Fontes do Guia Visual servidas daqui mesmo (sem Google Fonts: nenhum acesso vai para terceiros).
    get("/fonts/{name}") {
        val name = call.parameters["name"]
        val bytes = name?.takeIf { it in FONT_FILES }
            ?.let { object {}.javaClass.getResourceAsStream("/static/fonts/$it")?.use { input -> input.readBytes() } }
        if (bytes == null) {
            call.respondText("Não encontrado", status = HttpStatusCode.NotFound)
        } else {
            call.response.headers.append("Cache-Control", "public, max-age=31536000, immutable")
            call.respondBytes(bytes, ContentType("font", "ttf"))
        }
    }
    get("/privacidade") { call.respondPage("Política de privacidade", fragment("privacidade")) }
    get("/termos") { call.respondPage("Termos de uso", fragment("termos")) }
    get("/excluir-conta") { call.respondDeletionPage(DELETE_FORM) }

    rateLimit(AUTH_RATE_LIMIT) {
        post("/excluir-conta") {
            val params = call.receiveParameters()
            val email = params["email"].orEmpty().trim()
            val password = params["password"].orEmpty()
            val result = when {
                email.isBlank() || password.isBlank() ->
                    resultBox(false, "Preencha o e-mail e a senha.") + DELETE_FORM
                authRepository.deleteAccountByEmail(email, password) ->
                    resultBox(true, "Conta excluída. Seus dados foram apagados.")
                else ->
                    resultBox(false, "E-mail ou senha incorretos. Se não lembra a senha, peça a exclusão por e-mail (opção 3).") + DELETE_FORM
            }
            call.respondDeletionPage(result)
        }
    }
}

private val FONT_FILES = setOf("bricolage_grotesque.ttf", "atkinson_hyperlegible_next.ttf")

/** Página inicial do site: o que é o app e os links. Sem dado inventado e sem prometer o que não existe. */
private val HOME = """
<h1>Rede Cidadã</h1>
<p class="lead">Alertas comunitários de segurança e mobilidade em São Paulo, enviados por moradores.</p>
<div class="alerta"><strong>App independente.</strong> Não é um serviço do governo nem da polícia e não substitui os serviços de emergência. Em perigo, ligue <a href="tel:190">190</a>.</div>
<h2>Páginas</h2>
<ul class="links">
  <li><a href="/privacidade">Política de privacidade</a></li>
  <li><a href="/termos">Termos de uso</a></li>
  <li><a href="/excluir-conta">Excluir minha conta</a></li>
</ul>
""".trimIndent()

private val DELETE_FORM = """
<form method="post" action="/excluir-conta">
  <label for="email">E-mail da conta</label>
  <input id="email" name="email" type="email" autocomplete="email" required>
  <label for="password">Senha</label>
  <input id="password" name="password" type="password" autocomplete="current-password" required>
  <button type="submit">Excluir minha conta de vez</button>
  <p class="meta">A exclusão é imediata e não pode ser desfeita.</p>
</form>
""".trimIndent()

private fun resultBox(ok: Boolean, message: String) =
    """<div class="${if (ok) "ok" else "erro"}" role="status">$message</div>"""

private fun fragment(name: String): String =
    object {}.javaClass.getResource("/legal/$name.html")?.readText(Charsets.UTF_8)
        ?: error("Página legal não encontrada: $name")

private suspend fun ApplicationCall.respondDeletionPage(formArea: String) =
    respondPage("Excluir conta", fragment("excluir-conta").replace("{{FORM}}", formArea))

private suspend fun ApplicationCall.respondPage(title: String, body: String) {
    response.headers.append("Cache-Control", "no-store")
    response.headers.append("X-Content-Type-Options", "nosniff")
    response.headers.append("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; font-src 'self'; img-src 'self' data:; form-action 'self'")
    respondText(layout(title, body), ContentType.Text.Html.withParameter("charset", "utf-8"), HttpStatusCode.OK)
}

/** Escudo da marca (mesmo desenho do app, `RedeCidadaLogo`), em SVG embutido. */
private const val LOGO_SVG = """<svg class="logo" viewBox="0 0 100 100" aria-hidden="true">""" +
    """<path d="M50 6 88 20 88 48C88 72 71 88 50 95 29 88 12 72 12 48L12 20Z" fill="#1D3B8B" stroke="#FFFFFF" stroke-width="3"/>""" +
    """<path d="M50 15 79 26 79 47C79 66 66 79 50 85 34 79 21 66 21 47L21 26Z" fill="#FFFFFF" stroke="#1D3B8B" stroke-width="3.5" stroke-linejoin="round"/>""" +
    """<path d="M50 33 36 58 64 58Z" fill="none" stroke="#FF6B00" stroke-width="4.2" stroke-linecap="round" stroke-linejoin="round"/>""" +
    """<circle cx="50" cy="33" r="6.5" fill="#FF6B00"/><circle cx="36" cy="58" r="6.5" fill="#FF6B00"/><circle cx="64" cy="58" r="6.5" fill="#FF6B00"/></svg>"""

/**
 * Layout comum das páginas públicas, com os tokens do Guia Visual v1.0 (docs/design/GUIA_VISUAL.md §2.3):
 * neutros quentes, marinho na marca, azul nos links, laranja só como detalhe (nunca com texto branco),
 * Bricolage Grotesque nos títulos e Atkinson Hyperlegible no texto. Modo escuro automático.
 */
private fun layout(title: String, body: String) = """
<!doctype html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="color-scheme" content="light dark">
<title>$title · Rede Cidadã</title>
<style>
  @font-face { font-family:"Bricolage Grotesque"; src:url("/fonts/bricolage_grotesque.ttf") format("truetype"); font-weight:200 800; font-display:swap; }
  @font-face { font-family:"Atkinson Hyperlegible Next"; src:url("/fonts/atkinson_hyperlegible_next.ttf") format("truetype"); font-weight:200 800; font-display:swap; }
  :root {
    --fundo:#F6F4EF; --cartao:#FFFFFF; --faixa:#EEEBE5; --texto:#1D1C1A; --suave:#5C574F;
    --contorno:#7D776D; --linha:#DDD8CF; --primaria:#1D3B8B; --sobre-primaria:#FFFFFF; --marinho:#0A2540;
    --laranja:#FF6B00; --critico:#B91D20; --sobre-critico:#FFFFFF; --seguro:#1B6D24; --seguro-fundo:#E3F1E1;
    --critico-fundo:#FBE4E2; --foco:#005DB7;
  }
  @media (prefers-color-scheme: dark) {
    :root {
      --fundo:#121110; --cartao:#1B1A18; --faixa:#252321; --texto:#EDEAE4; --suave:#B3ADA3;
      --contorno:#8A847A; --linha:#36332F; --primaria:#AFC1FF; --sobre-primaria:#0A2540; --marinho:#0A2540;
      --laranja:#FF7A1A; --critico:#FFB4AC; --sobre-critico:#0A2540; --seguro:#88D982; --seguro-fundo:#1F2B1E;
      --critico-fundo:#3A1F1C; --foco:#A9C7FF;
    }
  }
  * { box-sizing:border-box; }
  body { margin:0; background:var(--fundo); color:var(--texto); font:17px/1.55 "Atkinson Hyperlegible Next",system-ui,sans-serif; }
  h1, h2, .marca { font-family:"Bricolage Grotesque",system-ui,sans-serif; }
  header { background:var(--marinho); padding:12px 16px; border-bottom:3px solid var(--laranja); }
  header a { display:inline-flex; align-items:center; gap:10px; min-height:48px; color:#FFFFFF; text-decoration:none; }
  .logo { width:36px; height:36px; flex:none; }
  .marca { font-weight:800; font-size:1.25rem; letter-spacing:.01em; }
  nav { display:flex; flex-wrap:wrap; gap:0 8px; padding:4px 8px; border-bottom:1px solid var(--linha); background:var(--cartao); }
  nav a { display:inline-flex; align-items:center; min-height:48px; padding:0 8px; color:var(--primaria); font-weight:700; text-decoration:none; border-radius:8px; }
  nav a[aria-current="page"] { text-decoration:underline; text-underline-offset:6px; text-decoration-thickness:3px; text-decoration-color:var(--laranja); }
  main { max-width:760px; margin:0 auto; padding:16px; }
  h1 { font-size:1.9rem; line-height:1.15; font-weight:800; margin:.5em 0 .2em; }
  h2 { font-size:1.3rem; line-height:1.25; font-weight:600; margin:1.6em 0 .4em; }
  h3 { font-size:1.05rem; margin:1.3em 0 .3em; }
  a { color:var(--primaria); text-underline-offset:3px; }
  a:focus-visible, button:focus-visible, input:focus-visible { outline:3px solid var(--foco); outline-offset:2px; }
  .meta { color:var(--suave); font-size:.92rem; }
  .lead { font-size:1.1rem; color:var(--suave); }
  .links { padding-left:1.2em; }
  .links a { display:inline-block; min-height:48px; line-height:48px; font-weight:700; }
  .tabela { overflow-x:auto; }
  table { border-collapse:collapse; width:100%; font-size:.95rem; background:var(--cartao); }
  th, td { border:1px solid var(--linha); padding:10px; text-align:left; vertical-align:top; }
  th { background:var(--faixa); }
  .alerta { border-left:4px solid var(--laranja); background:var(--cartao); border-radius:0 12px 12px 0; padding:12px 14px; margin:16px 0; }
  form { background:var(--cartao); border:1px solid var(--linha); border-radius:16px; padding:16px; display:grid; gap:8px; max-width:440px; }
  label { font-weight:700; }
  input { font:inherit; min-height:48px; padding:10px 12px; border:1px solid var(--contorno); border-radius:12px; background:var(--fundo); color:var(--texto); }
  button { font:inherit; font-weight:700; min-height:48px; padding:12px; border:0; border-radius:999px; background:var(--critico); color:var(--sobre-critico); cursor:pointer; margin-top:6px; }
  .ok, .erro { padding:12px 14px; border-radius:12px; margin:8px 0 12px; font-weight:700; }
  .ok { background:var(--seguro-fundo); color:var(--seguro); }
  .erro { background:var(--critico-fundo); color:var(--critico); }
  footer { max-width:760px; margin:0 auto; padding:24px 16px 40px; color:var(--suave); font-size:.92rem; border-top:1px solid var(--linha); }
  footer a { display:inline-block; min-height:48px; line-height:48px; }
</style>
</head>
<body>
<header><a href="/">$LOGO_SVG<span class="marca">Rede Cidadã</span></a></header>
<nav aria-label="Páginas">${navLinks(title)}</nav>
<main>
$body
</main>
<footer>App independente, sem ligação com governo ou polícia. Contato: <a href="mailto:suporte.redecidada@gmail.com">suporte.redecidada@gmail.com</a></footer>
</body>
</html>
""".trimIndent()

private fun navLinks(current: String): String = listOf(
    "Início" to "/", "Privacidade" to "/privacidade", "Termos de uso" to "/termos", "Excluir conta" to "/excluir-conta"
).joinToString("") { (label, href) ->
    val active = label == current || (label == "Privacidade" && current == "Política de privacidade")
    """<a href="$href"${if (active) " aria-current=\"page\"" else ""}>$label</a>"""
}
