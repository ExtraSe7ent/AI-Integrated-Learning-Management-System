import { useEffect, useRef, useState } from "react";
import { ArrowUpRight, Bot, Plus, Send, Sparkles } from "lucide-react";
import { agentApi, chatApi } from "../api/endpoints";
import { useAccount } from "../shared/AccountProvider";
import { KetNoiAgentDrawer } from "../shared/KetNoiAgent";
import { useLoad } from "../shared/UI";
import { date } from "../shared/format";

type Message = { role: "user" | "assistant"; content: string };
type Conversation = { id: string; title: string; updatedAt: string; messages: Message[] };

const SUGGESTIONS = ["Giải thích RESTful API bằng ví dụ", "Phân biệt PUT và PATCH", "Gợi ý 3 câu trắc nghiệm ôn tập cho bài học"];
const MAX_SAVED = 20;

/** Trợ lý AI của giảng viên (Figma 03 · 14): lịch sử trò chuyện lưu trên trình duyệt, gợi ý câu hỏi, trạng thái agent. */
export function TroLyAIGiangVien() {
  const { account } = useAccount();
  const key = `vju-chat-${account?.id ?? "me"}`;
  const [items, setItems] = useState<Conversation[]>(() => {
    try {
      return JSON.parse(localStorage.getItem(key) ?? "[]") as Conversation[];
    } catch {
      return [];
    }
  });
  const [currentId, setCurrentId] = useState<string>();
  const [input, setInput] = useState("");
  const [busy, setBusy] = useState(false);
  const agents = useLoad(() => agentApi.mine(), []);
  const [connecting, setConnecting] = useState(false);
  const body = useRef<HTMLDivElement>(null);
  const current = items.find((c) => c.id === currentId);

  useEffect(() => {
    localStorage.setItem(key, JSON.stringify(items.slice(0, MAX_SAVED)));
  }, [items, key]);
  useEffect(() => {
    body.current?.scrollTo({ top: body.current.scrollHeight });
  }, [current?.messages.length]);

  const send = async (text: string) => {
    const question = text.trim();
    if (!question || busy) return;
    const id = current?.id ?? crypto.randomUUID();
    const messages: Message[] = [...(current?.messages ?? []), { role: "user", content: question }];
    const save = (list: Message[]) =>
      setItems((all) => [
        { id, title: current?.title ?? question.slice(0, 60), updatedAt: new Date().toISOString(), messages: list },
        ...all.filter((c) => c.id !== id),
      ]);
    save(messages);
    setCurrentId(id);
    setInput("");
    setBusy(true);
    try {
      const { reply } = await chatApi.send(messages);
      save([...messages, { role: "assistant", content: reply }]);
    } catch (e) {
      save([...messages, { role: "assistant", content: (e as Error).message }]);
    } finally {
      setBusy(false);
    }
  };

  const connected = (agents.data?.connections.length ?? 0) > 0;
  return (
    <>
      <div className="page-head">
        <h1>Trợ lý AI</h1>
        <div className="row" style={{ gap: 12 }}>
          {agents.data && (
            <span className={`badge dot ${connected ? "green" : ""}`}>
              {connected ? `${agents.data.connections[0].clientName} đã kết nối` : "Chưa kết nối agent"}
            </span>
          )}
          <button className="btn" onClick={() => setConnecting(true)}>
            <Bot size={18} /> Kết nối agent AI
          </button>
        </div>
      </div>
      <div className="card chat-page">
        <aside className="chat-history">
          <button className="btn chat-new" onClick={() => setCurrentId(undefined)}>
            <Plus size={18} /> Cuộc trò chuyện mới
          </button>
          <div className="chat-history-title">Lịch sử trò chuyện</div>
          {items.length === 0 && <p className="small-13 muted">Chưa có cuộc trò chuyện nào.</p>}
          {items.map((c) => (
            <button key={c.id} className={`chat-history-item ${c.id === currentId ? "on" : ""}`} onClick={() => setCurrentId(c.id)}>
              <span className="name">{c.title}</span>
              <span className="sub">{date(c.updatedAt)}</span>
            </button>
          ))}
        </aside>
        <section className="chat-main">
          <div className="chat-main-head">
            <Sparkles size={16} /> Hỏi đáp theo học liệu
          </div>
          <div className="chat-main-body" ref={body}>
            {!current ? (
              <div className="chat-welcome">
                <h2>Bạn cần chuẩn bị nội dung nào?</h2>
                <p className="muted">Chọn một câu hỏi bên dưới hoặc nhập câu hỏi của bạn.</p>
                {SUGGESTIONS.map((s) => (
                  <button key={s} className="chat-suggestion" onClick={() => send(s)}>
                    {s} <ArrowUpRight size={16} />
                  </button>
                ))}
              </div>
            ) : (
              current.messages.map((m, i) => (
                <div key={i} className={`chat-msg ${m.role}`}>
                  {m.content}
                </div>
              ))
            )}
            {busy && <div className="chat-msg assistant muted">Đang trả lời…</div>}
          </div>
          <div className="chat-compose">
            <input
              className="input"
              placeholder="Hỏi về nội dung bài học…"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={(e) => e.key === "Enter" && send(input)}
            />
            <button className="btn primary chat-send" disabled={busy || !input.trim()} onClick={() => send(input)} aria-label="Gửi">
              <Send size={18} />
            </button>
          </div>
          <p className="chat-note">AI có thể mắc lỗi. Hãy kiểm tra nguồn và đối chiếu với bài giảng. Không dùng trợ lý để giải hộ bài kiểm tra đang mở.</p>
        </section>
      </div>
      {connecting && <KetNoiAgentDrawer onClose={() => setConnecting(false)} onChanged={agents.reload} />}
    </>
  );
}
