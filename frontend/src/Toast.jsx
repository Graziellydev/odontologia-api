import { useEffect, useRef, useState } from 'react';
import './Toast.css';

export default function Toast({ mensagem, aoFechar }) {
  const [visivel, setVisivel] = useState(true);
  const [fechando, setFechando] = useState(false);
  const fechamento = useRef(null);
  const automatico = useRef(null);
  const fecharRef = useRef(aoFechar);
  useEffect(() => { fecharRef.current = aoFechar; }, [aoFechar]);
  useEffect(() => {
    automatico.current = setTimeout(() => {
      setFechando(true);
      fechamento.current = setTimeout(() => { setVisivel(false); fecharRef.current?.(); }, 200);
    }, 4800);
    return () => { clearTimeout(automatico.current); clearTimeout(fechamento.current); };
  }, [mensagem]);
  if (!mensagem || !visivel) return null;
  return <div className={`toast-confirmacao${fechando ? ' toast-saindo' : ''}`} role="status"><span>{mensagem}</span><button type="button" aria-label="Fechar notificação" disabled={fechando} onClick={() => { clearTimeout(automatico.current); setFechando(true); fechamento.current = setTimeout(() => { setVisivel(false); fecharRef.current?.(); }, 200); }}>×</button></div>;
}
