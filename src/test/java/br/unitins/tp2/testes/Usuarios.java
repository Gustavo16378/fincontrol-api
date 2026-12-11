package br.unitins.tp2.testes;

// Usuarios do import.sql usados nos testes com @QuarkusTest. O "sub" e o keycloakId do seed: com ele o
// UsuarioLogadoService e o ContaAtivaAugmentor encontram o perfil local, como num login de verdade.
// Uso: @TestSecurity(user = Usuarios.ADMIN, roles = "ADMIN")
//      @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.ADMIN_SUB))
public final class Usuarios {

    public static final String ADMIN = "admin@fincontrol.com";
    public static final String ADMIN_SUB = "0f1c2a3b-0000-4000-8000-000000000001";

    // Joao: USER no plano Empreendedor (id 2)
    public static final String JOAO = "joao@email.com";
    public static final String JOAO_SUB = "0f1c2a3b-0000-4000-8000-000000000002";
    public static final long JOAO_ID = 2;

    // Bruno: USER no Empreendedor mensal (id 5), sem dados operacionais no seed
    public static final String BRUNO = "bruno@email.com";
    public static final String BRUNO_SUB = "0f1c2a3b-0000-4000-8000-000000000005";
    public static final long BRUNO_ID = 5;

    // Diego: USER no plano Gratuito (id 7), mostra os bloqueios por plano (RN17)
    public static final String DIEGO = "diego@email.com";
    public static final String DIEGO_SUB = "0f1c2a3b-0000-4000-8000-000000000007";
    public static final long DIEGO_ID = 7;

    // Patricia: USER no Gratuito (id 8), sem dados no seed: os testes do painel montam os dados dela
    public static final String PATRICIA = "patricia@email.com";
    public static final String PATRICIA_SUB = "0f1c2a3b-0000-4000-8000-000000000008";
    public static final long PATRICIA_ID = 8;

    private Usuarios() {
    }
}
