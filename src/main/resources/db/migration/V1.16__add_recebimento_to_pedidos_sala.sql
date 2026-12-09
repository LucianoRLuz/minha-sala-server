-- SCRUM-233: guarda quando a mensagem (e-mail) do pedido chegou e quando a secretaria o digitou.
-- Pedidos antigos não têm essa informação; usam o momento da migração nas duas colunas.
ALTER TABLE pedidos_sala ADD COLUMN recebido_em TIMESTAMP;
ALTER TABLE pedidos_sala ADD COLUMN registrado_em TIMESTAMP;

UPDATE pedidos_sala SET recebido_em = CURRENT_TIMESTAMP, registrado_em = CURRENT_TIMESTAMP;

ALTER TABLE pedidos_sala ALTER COLUMN recebido_em SET NOT NULL;
ALTER TABLE pedidos_sala ALTER COLUMN registrado_em SET NOT NULL;
