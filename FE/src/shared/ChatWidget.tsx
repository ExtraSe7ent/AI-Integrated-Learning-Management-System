import { useEffect, useRef, useState } from "react";
import { Loader2, Send, Sparkles, X } from "lucide-react";
import { chatApi } from "../api/endpoints";

type Turn = { role: "user" | "assistant"; content: string };

/** Nút "Trợ lý AI" nổi ở góc màn hình, mở khung chat với trợ lý AI (model Vilao). */
export function ChatFab() {
  const [open, setOpen] = useState(false);
  return (
    <>
      <button className="fab-ai" onClick={() => setOpen((o) => !o)}>
        <Sparkles size={18} /> Trợ lý AI
      </button>
      {open && <ChatPanel onClose={() => setOpen(false)} />}
    </>
  );
}

function ChatPanel({ onClose }: { onClose: () => void }) {
  const [turns, setTurns] = useState<Turn[]>([]);
  const [input, setInput] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string>();
  const bodyRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    bodyRef.current?.scrollTo({ top: bodyRef.current.scrollHeight });
  }, [turns, busy]);

  const send = async () => {
    const content = input.trim();
    if (!content || busy) return;
    const next: Turn[] = [...turns, { role: "user", content }];
    setTurns(next);
    setInput("");
    setBusy(true);
    setError(undefined);
    try {
      const result = await chatApi.send(next);
      setTurns((list) => [...list, { role: "assistant", content: result.reply }]);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="chat-panel" role="dialog" aria-modal="false">
      <div className="chat-head">
        <span className="row small strong">
          <Sparkles size={15} /> Trợ lý AI
        </span>
        <button className="btn ghost sm" onClick={onClose} aria-label="Đóng">
          <X size={16} />
        </button>
      </div>
      <div className="chat-body" ref={bodyRef}>
        {turns.length === 0 && (
          <div className="chat-empty">Hỏi trợ lý AI bất cứ điều gì: soạn bài, ôn tập, giải thích kiến thức...</div>
        )}
        {turns.map((t, i) => (
          <div key={i} className={`chat-bubble ${t.role}`}>
            {t.content}
          </div>
        ))}
        {busy && (
          <div className="chat-bubble assistant">
            <Loader2 size={14} className="spin" /> Đang trả lời…
          </div>
        )}
        {error && <div className="chat-bubble error">{error}</div>}
      </div>
      <div className="chat-input-row">
        <textarea
          className="textarea sm"
          rows={1}
          placeholder="Nhập câu hỏi..."
          value={input}
          onChange={(e) => setInput(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === "Enter" && !e.shiftKey) {
              e.preventDefault();
              send();
            }
          }}
        />
        <button className="btn primary sm" disabled={busy || !input.trim()} onClick={send} aria-label="Gửi">
          <Send size={15} />
        </button>
      </div>
    </div>
  );
}
