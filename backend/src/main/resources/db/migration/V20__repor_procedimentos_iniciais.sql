-- Repõe os procedimentos iniciais sem alterar registros já existentes.
INSERT INTO procedimentos (nome, especialidade, exige_dente, exige_classe, ativo) VALUES
    ('Restauração', 'Dentística', TRUE, TRUE, TRUE),
    ('Endodontia', 'Endodontia', TRUE, FALSE, TRUE),
    ('Extração', 'Cirurgia', TRUE, FALSE, TRUE),
    ('Raspagem periodontal', 'Periodontia', FALSE, FALSE, TRUE),
    ('Profilaxia', 'Periodontia', FALSE, FALSE, TRUE)
ON CONFLICT (nome) DO NOTHING;
