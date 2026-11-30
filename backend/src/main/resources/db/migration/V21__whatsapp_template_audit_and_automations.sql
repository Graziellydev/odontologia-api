ALTER TABLE templates_mensagem
    ADD COLUMN atualizado_por_id BIGINT REFERENCES usuarios(id),
    ADD COLUMN atualizado_em TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE TABLE automacoes_whatsapp (
    codigo                 VARCHAR(50) PRIMARY KEY,
    descricao              VARCHAR(200) NOT NULL,
    evento_disparador      VARCHAR(80) NOT NULL,
    antecedencia_minutos   INTEGER NOT NULL DEFAULT 0 CHECK (antecedencia_minutos >= 0),
    template_codigo        VARCHAR(50) NOT NULL REFERENCES templates_mensagem(codigo),
    ativo                  BOOLEAN NOT NULL DEFAULT TRUE,
    atualizado_por_id      BIGINT REFERENCES usuarios(id),
    atualizado_em          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE execucoes_automacao_whatsapp (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    automacao_codigo       VARCHAR(50) NOT NULL REFERENCES automacoes_whatsapp(codigo),
    iniciada_em            TIMESTAMPTZ NOT NULL DEFAULT now(),
    concluida_em           TIMESTAMPTZ,
    resultado              VARCHAR(20) NOT NULL
        CHECK (resultado IN ('PROCESSANDO', 'PREPARADA', 'DESATIVADA', 'FALHA')),
    registros_preparados   INTEGER NOT NULL DEFAULT 0 CHECK (registros_preparados >= 0),
    erro_resumido          VARCHAR(1000)
);

CREATE INDEX idx_execucoes_automacao_whatsapp_recente
    ON execucoes_automacao_whatsapp (automacao_codigo, iniciada_em DESC, id DESC);

INSERT INTO automacoes_whatsapp
    (codigo, descricao, evento_disparador, antecedencia_minutos, template_codigo)
VALUES
    ('LEMBRETE_24H', 'Lembrete de consulta 24 horas antes', 'CONSULTA_AGENDADA', 1440, 'LEMBRETE_24H'),
    ('AVISO_REMARCACAO', 'Aviso de consulta remarcada', 'CONSULTA_REMARCADA', 0, 'AVISO_REMARCACAO'),
    ('AVISO_CANCELAMENTO', 'Aviso de consulta cancelada', 'CONSULTA_CANCELADA', 0, 'AVISO_CANCELAMENTO'),
    ('OFERTA_VAGA_DESISTENCIA', 'Chamada rápida de vaga', 'VAGA_LIBERADA', 0, 'OFERTA_VAGA_DESISTENCIA'),
    ('PESQUISA_SATISFACAO', 'Fim do tratamento e pesquisa de satisfação', 'TRATAMENTO_CONCLUIDO', 0, 'PESQUISA_SATISFACAO');
