import { useEffect, useState } from "react";

const STORAGE_KEY = "accessibility-scale";
const MIN_SCALE = 90;
const MAX_SCALE = 130;
const DEFAULT_SCALE = 100;
const ALLOWED_SCALES = [90, 100, 110, 120, 130];

function readSavedScale() {
  try {
    const savedScale = Number(window.localStorage.getItem(STORAGE_KEY));
    return ALLOWED_SCALES.includes(savedScale) ? savedScale : DEFAULT_SCALE;
  } catch {
    return DEFAULT_SCALE;
  }
}

export default function AccessibilityWidget() {
  const [scale, setScale] = useState(readSavedScale);

  useEffect(() => {
    document.documentElement.style.zoom = `${scale}%`;
    try {
      window.localStorage.setItem(STORAGE_KEY, String(scale));
    } catch {
      // Keep the selected scale active for this session if storage is unavailable.
    }
  }, [scale]);

  return (
    <section aria-label="Ajuste do tamanho da interface" style={styles.container}>
      <button
        type="button"
        aria-label="Diminuir tamanho da interface"
        disabled={scale <= MIN_SCALE}
        onClick={() => setScale((current) => Math.max(MIN_SCALE, current - 10))}
        style={scale <= MIN_SCALE ? styles.disabledButton : styles.button}
      >
        A-
      </button>
      <button
        type="button"
        aria-label="Restaurar tamanho padrão da interface, 100%"
        aria-pressed={scale === DEFAULT_SCALE}
        onClick={() => setScale(DEFAULT_SCALE)}
        style={styles.button}
      >
        100%
      </button>
      <button
        type="button"
        aria-label="Aumentar tamanho da interface"
        disabled={scale >= MAX_SCALE}
        onClick={() => setScale((current) => Math.min(MAX_SCALE, current + 10))}
        style={scale >= MAX_SCALE ? styles.disabledButton : styles.button}
      >
        A+
      </button>
      <span aria-live="polite" style={styles.status}>
        {scale}%
      </span>
    </section>
  );
}

const styles = {
  container: {
    position: "fixed",
    right: "16px",
    bottom: "16px",
    zIndex: 2000,
    display: "flex",
    alignItems: "center",
    gap: "6px",
    padding: "8px",
    border: "1px solid #cbd5e1",
    borderRadius: "10px",
    background: "#ffffff",
    boxShadow: "0 4px 16px rgb(15 23 42 / 18%)",
    color: "#1e293b",
    fontFamily: "Arial, sans-serif",
  },
  button: {
    minWidth: "42px",
    minHeight: "38px",
    padding: "6px 9px",
    border: "1px solid #94a3b8",
    borderRadius: "6px",
    background: "#ffffff",
    color: "#1e293b",
    font: "inherit",
    fontWeight: 700,
    cursor: "pointer",
  },
  disabledButton: {
    minWidth: "42px",
    minHeight: "38px",
    padding: "6px 9px",
    border: "1px solid #94a3b8",
    borderRadius: "6px",
    background: "#f1f5f9",
    color: "#64748b",
    font: "inherit",
    fontWeight: 700,
    cursor: "not-allowed",
  },
  status: {
    minWidth: "38px",
    textAlign: "center",
    fontSize: "12px",
    fontWeight: 700,
  },
};
