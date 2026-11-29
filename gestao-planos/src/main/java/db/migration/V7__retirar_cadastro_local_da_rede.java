package db.migration;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * Parte 2, etapa 3: a gestão deixa de manter o cadastro mestre de aeroportos e aerovias, que passa a ser do
 * microsserviço de cadastro (mesmos códigos e identificadores da carga inicial).
 * <p>
 * Planos, trechos e reservas continuam guardando os identificadores ("POA", "R1"...) como colunas simples:
 * os dados existentes são preservados. Removem-se apenas as chaves estrangeiras para as tabelas do cadastro
 * e as próprias tabelas. A migração é em Java porque as chaves foram criadas sem nome na V1 e o H2 gerou
 * nomes automáticos, que precisam ser consultados no catálogo.
 */
public class V7__retirar_cadastro_local_da_rede extends BaseJavaMigration {

    private static final String CHAVES_PARA_O_CADASTRO = """
            SELECT tc.TABLE_NAME, tc.CONSTRAINT_NAME
              FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc
              JOIN INFORMATION_SCHEMA.REFERENTIAL_CONSTRAINTS rc
                ON rc.CONSTRAINT_SCHEMA = tc.CONSTRAINT_SCHEMA AND rc.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
              JOIN INFORMATION_SCHEMA.TABLE_CONSTRAINTS pk
                ON pk.CONSTRAINT_SCHEMA = rc.UNIQUE_CONSTRAINT_SCHEMA AND pk.CONSTRAINT_NAME = rc.UNIQUE_CONSTRAINT_NAME
             WHERE tc.CONSTRAINT_TYPE = 'FOREIGN KEY'
               AND tc.TABLE_SCHEMA = SCHEMA()
               AND pk.TABLE_NAME IN ('AEROPORTOS', 'AEROVIAS')
               AND tc.TABLE_NAME NOT IN ('AEROPORTOS', 'AEROVIAS')
            """;

    @Override
    public void migrate(Context context) throws Exception {
        Connection conexao = context.getConnection();
        List<String[]> chaves = new ArrayList<>();
        try (Statement consulta = conexao.createStatement(); ResultSet r = consulta.executeQuery(CHAVES_PARA_O_CADASTRO)) {
            while (r.next()) {
                chaves.add(new String[] {r.getString(1), r.getString(2)});
            }
        }
        try (Statement alteracao = conexao.createStatement()) {
            for (String[] chave : chaves) {
                alteracao.execute("ALTER TABLE \"" + chave[0] + "\" DROP CONSTRAINT \"" + chave[1] + "\"");
            }
            alteracao.execute("DROP TABLE aerovias");
            alteracao.execute("DROP TABLE aeroportos");
        }
    }
}
