import { useState } from "react";
import { BellRing, ExternalLink, FileText, Send, X } from "lucide-react";
import { feedbackApi } from "../api/endpoints";
import { openFile } from "../api/client";
import type { FeedbackView } from "../api/types";
import { Drawer, Loading, useAction, useLoad } from "./UI";
import { dateTime } from "./format";
import { useBackClose } from "./native";

/** Nhãn trạng thái góp ý như mỗi bên nhìn thấy (Hình 46, 52). */
export function feedbackLabel(f: FeedbackView, side: "lecturer" | "leader"): { text: string; tone: string } {
  if (f.status === "CLOSED") return { text: "Đã đóng · đã ổn", tone: "green" };
  if (side === "lecturer") {
    if (f.status === "OPEN")
      return f.flag === "REOPENED"
        ? { text: "Được mở lại", tone: "amber" }
        : f.flag === "REMINDED"
          ? { text: "Trưởng nhóm nhắc lại", tone: "red" }
          : { text: "Mới", tone: "red" };
    return { text: "Đang chờ trưởng nhóm", tone: "blue" };
  }
  if (f.status === "KEPT") return { text: `GV giữ nguyên${f.leaderUnread ? " · có phản hồi mới" : ""}`, tone: "amber" };
  if (f.status === "FIXED") return { text: `GV đã sửa · ${dateTime(f.updatedAt)}`, tone: "green" };
  if (!f.seenByLecturerAt) return { text: `Chưa xem · gửi ${dateTime(f.createdAt)}`, tone: "red" };
  return { text: f.flag === "REOPENED" ? "Đã mở lại · Chờ GV sửa" : "Chờ GV sửa", tone: "" };
}

export function needsLeader(f: FeedbackView) {
  return f.status === "KEPT" || f.status === "FIXED" || f.canRemind;
}

export function FeedbackRow({ f, side, onOpen }: { f: FeedbackView; side: "lecturer" | "leader"; onOpen: () => void }) {
  const label = feedbackLabel(f, side);
  return (
    <div className="fb-row" onClick={onOpen}>
      <div className="title">{f.targetLabel}</div>
      <div className="content">{f.content}</div>
      <div className={`state ${label.tone}`}>
        <span className="dot" />
        {label.text}
      </div>
    </div>
  );
}

const KIND: Record<string, string> = {
  COMMENT: "Góp ý",
  KEEP: "Giữ nguyên · lý do",
  FIXED: "Đã sửa",
  REPLY: "Trả lời",
  REMIND: "Nhắc giảng viên",
  CONFIRM: "Xác nhận",
  REOPEN: "Mở lại",
};

export function Thread({ f, me }: { f: FeedbackView; me?: string }) {
  return (
    <div className="thread">
      {f.messages.map((m) => (
        <div key={m.id} className="msg">
          <div className="who">
            <span title={`${m.authorRole} · ${KIND[m.kind] ?? m.kind}`}>{m.authorId === me ? "Bạn" : m.authorName}</span>
            <span className="time">{dateTime(m.createdAt)}</span>
          </div>
          <div className="bubble">{m.content}</div>
        </div>
      ))}
    </div>
  );
}

/**
 * Chi tiết một góp ý. Giảng viên: "Giữ nguyên" (bắt buộc lý do) hoặc "Đã sửa" (chọn bản đã sửa) – Hình 47.
 * Trưởng nhóm: trả lời, đồng ý đóng, xác nhận đã ổn, gửi góp ý bổ sung, nhắc giảng viên, mở lại – Hình 53.
 */
export function FeedbackDetail({
  id,
  side,
  me,
  files = [],
  onOpenMaterial,
  onClose,
  onChanged,
}: {
  id: string;
  side: "lecturer" | "leader";
  me?: string;
  files?: string[];
  onOpenMaterial?: (f: FeedbackView) => void;
  onClose: () => void;
  onChanged: () => void;
}) {
  useBackClose(onClose);
  const { data, setData, error } = useLoad(() => feedbackApi.get(id), [id]);
  const { run, busy } = useAction();
  const [mode, setMode] = useState<"keep" | "fixed" | undefined>();
  const [text, setText] = useState("");
  const [file, setFile] = useState("");

  const act = async (action: () => Promise<FeedbackView>, message: string) => {
    const result = await run(action, message);
    if (result) {
      setData(result);
      setMode(undefined);
      setText("");
      onChanged();
    }
  };

  if (!data) return <Drawer title="Góp ý học liệu" onClose={onClose}><Loading error={error} /></Drawer>;
  const label = feedbackLabel(data, side);
  const reply = side === "leader" && (data.status === "KEPT" || data.status === "FIXED");

  return (
    <>
      <div className="drawer-overlay" onClick={onClose} />
      <aside className="drawer compose" role="dialog" aria-modal="true" aria-labelledby="feedback-title">
        <div className="compose-head">
          <h2 id="feedback-title">{data.targetLabel}</h2>
          <button className="row-action" onClick={onClose} aria-label="Đóng">
            <X size={18} />
          </button>
        </div>

        <section className="compose-section">
          <div className="compose-title">Nội dung được góp ý</div>
          <div className="compose-kv">
            <div>
              <span>Bài học</span>
              <strong>{data.lessonTitle}</strong>
            </div>
            <div>
              <span>Học liệu</span>
              <strong>{data.targetLabel}</strong>
            </div>
            <div>
              <span>Trạng thái</span>
              <strong>
                <span className={`tag ${label.tone === "green" ? "green" : label.tone === "amber" ? "amber" : "gray"}`}>{label.text}</span>
              </strong>
            </div>
            <div>
              <span>{side === "lecturer" ? "Người gửi" : "Giảng viên"}</span>
              <strong>{side === "lecturer" ? `${data.leaderName} · Trưởng nhóm HP` : data.lecturerName}</strong>
            </div>
            {side === "leader" && data.status === "OPEN" && (
              <div>
                <span>Lần nhắc gần nhất</span>
                <strong>{data.lastRemindedAt ? dateTime(data.lastRemindedAt) : "Chưa nhắc"}</strong>
              </div>
            )}
          </div>
          {onOpenMaterial && (
            <button className="btn sm" style={{ alignSelf: "flex-start" }} onClick={() => onOpenMaterial(data)}>
              <ExternalLink size={16} /> Mở học liệu
            </button>
          )}
        </section>

        <section className="compose-section">
          <div className="compose-title">Trao đổi</div>
          <Thread f={data} me={me} />
        </section>

        {side === "lecturer" && data.status === "OPEN" && (
          <section className="compose-section">
            {!mode && (
              <>
                <p className="small-13 muted">Bạn sửa học liệu theo góp ý, hoặc giữ nguyên kèm lý do để trưởng nhóm xem xét.</p>
                <div className="compose-actions">
                  <button className="btn" onClick={() => setMode("keep")}>
                    Giữ nguyên
                  </button>
                  <button className="btn primary" onClick={() => setMode("fixed")}>
                    Đã sửa
                  </button>
                </div>
              </>
            )}
            {mode === "keep" && (
              <>
                <div className="compose-title">Lý do giữ nguyên</div>
                <textarea className="compose-field" aria-label="Lý do giữ nguyên" value={text} onChange={(e) => setText(e.target.value)} />
                <p className="small-13 muted">Bắt buộc nhập. Trưởng nhóm sẽ đọc và quyết định đóng hay trao đổi tiếp.</p>
                <div className="compose-actions">
                  <button className="btn" onClick={() => setMode(undefined)}>
                    Hủy
                  </button>
                  <button className="btn primary" disabled={busy || !text.trim()} onClick={() => act(() => feedbackApi.keep(id, text), "Đã gửi lý do giữ nguyên")}>
                    <Send size={16} /> Gửi lý do
                  </button>
                </div>
              </>
            )}
            {mode === "fixed" && (
              <>
                <div className="compose-title">Chọn bản đã sửa</div>
                <select className="select" aria-label="Chọn bản đã sửa" value={file} onChange={(e) => setFile(e.target.value)}>
                  <option value="">Không đính kèm tệp</option>
                  {files.map((f) => (
                    <option key={f}>{f}</option>
                  ))}
                </select>
                <textarea
                  className="compose-field"
                  aria-label="Ghi chú cho trưởng nhóm"
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  placeholder="Ví dụ: Đã bổ sung ví dụ ở trang 2."
                />
                <div className="compose-actions">
                  <button className="btn" onClick={() => setMode(undefined)}>
                    Hủy
                  </button>
                  <button className="btn primary" disabled={busy} onClick={() => act(() => feedbackApi.fixed(id, file, text), "Đã gửi, đã sửa")}>
                    <Send size={16} /> Gửi, đã sửa
                  </button>
                </div>
              </>
            )}
          </section>
        )}
        {side === "lecturer" && (data.status === "KEPT" || data.status === "FIXED") && (
          <div className="notice blue">Bạn không cần làm gì thêm. Bạn sẽ nhận thông báo khi trưởng nhóm phản hồi.</div>
        )}

        {side === "leader" && data.status === "FIXED" && data.revisedFileName && (
          <div className="import-file">
            <span className="icon-tile red">
              <FileText size={18} />
            </span>
            <div className="grow">
              <div className="name">{data.revisedFileName}</div>
              <div className="sub">Bản mới · {dateTime(data.updatedAt)}</div>
            </div>
            {onOpenMaterial && (
              <button className="link" onClick={() => onOpenMaterial(data)}>
                Xem tệp mới
              </button>
            )}
          </div>
        )}
        {reply && (
          <section className="compose-section">
            <div className="compose-title">{data.status === "KEPT" ? "Trả lời giảng viên" : "Góp ý bổ sung"}</div>
            <textarea
              className="compose-field"
              aria-label={data.status === "KEPT" ? "Trả lời giảng viên" : "Góp ý bổ sung"}
              placeholder={data.status === "KEPT" ? "Nhập trả lời cho giảng viên…" : "Nhập góp ý bổ sung…"}
              value={text}
              onChange={(e) => setText(e.target.value)}
            />
            <div className="compose-actions">
              <button className="btn" disabled={busy} onClick={() => act(() => feedbackApi.close(id), "Đã xác nhận, góp ý đã đóng")}>
                {data.status === "KEPT" ? "Đồng ý, đóng góp ý" : "Xác nhận đã ổn"}
              </button>
              <button
                className="btn primary"
                disabled={busy || !text.trim()}
                onClick={() => act(() => feedbackApi.reply(id, text), "Đã gửi, góp ý được mở lại cho giảng viên")}
              >
                <Send size={16} /> {data.status === "KEPT" ? "Gửi trả lời" : "Gửi góp ý bổ sung"}
              </button>
            </div>
          </section>
        )}
        {side === "leader" && data.status === "OPEN" && (
          <section className="compose-section">
            <p className="small-13 muted">
              {!data.seenByLecturerAt
                ? data.canRemind
                  ? "Giảng viên chưa mở góp ý này sau hơn 24 giờ. Bạn có thể nhắc giảng viên, tối đa một lần mỗi 24 giờ."
                  : "Giảng viên chưa mở góp ý. Bạn có thể nhắc khi góp ý đã gửi quá 24 giờ, tối đa một lần mỗi 24 giờ."
                : "Giảng viên đã xem góp ý, đang chờ giảng viên xử lý."}
            </p>
            <div className="compose-actions">
              <button className="btn" onClick={onClose}>
                Đóng
              </button>
              <button className="btn primary" disabled={busy || !data.canRemind} onClick={() => act(() => feedbackApi.remind(id), "Đã nhắc giảng viên")}>
                <BellRing size={16} /> Nhắc giảng viên
              </button>
            </div>
          </section>
        )}
        {side === "leader" && data.status === "CLOSED" && (
          <div className="notice green row between">
            <span>Đã xác nhận, góp ý đã đóng.</span>
            <button className="btn sm" disabled={busy} onClick={() => act(() => feedbackApi.reopen(id), "Đã mở lại góp ý")}>
              Mở lại góp ý
            </button>
          </div>
        )}
      </aside>
    </>
  );
}

export async function openRevised(name: string, slideUrl?: string, refs: { id: string; fileName?: string }[] = []) {
  const ref = refs.find((r) => r.fileName === name);
  if (ref) return openFile(`/api/files/references/${ref.id}`, name);
  if (slideUrl) return openFile(slideUrl, name);
}
