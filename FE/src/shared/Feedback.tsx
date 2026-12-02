import { useState } from "react";
import { BellRing, CheckCircle2, ExternalLink, FileText } from "lucide-react";
import { feedbackApi } from "../api/endpoints";
import { openFile } from "../api/client";
import type { FeedbackView } from "../api/types";
import { Drawer, Field, Loading, useAction, useLoad } from "./UI";
import { dateTime } from "./format";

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
    <div className="list-item click" onClick={onOpen}>
      <div className="grow">
        <div className="row between">
          <span className="strong">{f.targetLabel}</span>
          <span className={`badge ${label.tone}`}>{label.text}</span>
        </div>
        <div className="small muted">{f.lessonTitle}</div>
        <div className="small" style={{ display: "-webkit-box", WebkitLineClamp: 2, WebkitBoxOrient: "vertical", overflow: "hidden" }}>
          {f.content}
        </div>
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
        <div key={m.id} className={`bubble ${m.authorId === me ? "mine" : ""}`}>
          <div className="who">
            {m.authorName} · {m.authorRole} · {KIND[m.kind] ?? m.kind} · {dateTime(m.createdAt)}
          </div>
          <div style={{ whiteSpace: "pre-wrap" }}>{m.content}</div>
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

  return (
    <Drawer title="Chi tiết góp ý" onClose={onClose} wide>
      <div className="stack">
        <div className="row between">
          <div>
            <div className="strong">{data.targetLabel}</div>
            <div className="small muted">
              {data.courseCode} · {data.lessonTitle}
            </div>
          </div>
          <span className={`badge ${label.tone}`}>{label.text}</span>
        </div>
        <div className="small muted">
          {side === "lecturer" ? `Người gửi: ${data.leaderName} · Trưởng nhóm HP` : `Giảng viên: ${data.lecturerName}`} · Gửi lúc{" "}
          {dateTime(data.createdAt)}
        </div>
        {onOpenMaterial && (
          <button className="btn" style={{ alignSelf: "flex-start" }} onClick={() => onOpenMaterial(data)}>
            <ExternalLink size={15} /> Mở học liệu
          </button>
        )}
        <h3 className="mt-s">Nội dung trao đổi</h3>
        <Thread f={data} me={me} />

        {side === "lecturer" && data.status === "OPEN" && (
          <div className="card mt">
            {!mode && (
              <>
                <p className="muted mb">Bạn sửa học liệu theo góp ý, hoặc giữ nguyên kèm lý do để trưởng nhóm xem xét.</p>
                <div className="row">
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
              <div className="stack">
                <Field label="Lý do giữ nguyên" hint="Bắt buộc nhập. Trưởng nhóm sẽ đọc và quyết định đóng hay trao đổi tiếp.">
                  <textarea className="textarea" value={text} onChange={(e) => setText(e.target.value)} />
                </Field>
                <div className="row">
                  <button className="btn" onClick={() => setMode(undefined)}>
                    Hủy
                  </button>
                  <button className="btn primary" disabled={busy || !text.trim()} onClick={() => act(() => feedbackApi.keep(id, text), "Đã gửi lý do giữ nguyên")}>
                    Gửi lý do
                  </button>
                </div>
              </div>
            )}
            {mode === "fixed" && (
              <div className="stack">
                <Field label="Chọn bản đã sửa">
                  <select className="select" value={file} onChange={(e) => setFile(e.target.value)}>
                    <option value="">Không đính kèm tệp</option>
                    {files.map((f) => (
                      <option key={f}>{f}</option>
                    ))}
                  </select>
                </Field>
                <Field label="Ghi chú cho trưởng nhóm">
                  <textarea className="textarea" value={text} onChange={(e) => setText(e.target.value)} placeholder="Ví dụ: Đã bổ sung ví dụ ở trang 2." />
                </Field>
                <div className="row">
                  <button className="btn" onClick={() => setMode(undefined)}>
                    Hủy
                  </button>
                  <button className="btn primary" disabled={busy} onClick={() => act(() => feedbackApi.fixed(id, file, text), "Đã gửi, đã sửa")}>
                    Gửi, đã sửa
                  </button>
                </div>
              </div>
            )}
          </div>
        )}
        {side === "lecturer" && (data.status === "KEPT" || data.status === "FIXED") && (
          <div className="notice blue">Bạn không cần làm gì thêm. Bạn sẽ nhận thông báo khi trưởng nhóm phản hồi.</div>
        )}

        {side === "leader" && data.status === "FIXED" && data.revisedFileName && (
          <div className="card row">
            <FileText size={18} className="red" />
            <div className="grow">
              <div className="small muted">Bản mới</div>
              <div className="strong">{data.revisedFileName}</div>
              <div className="small muted">{dateTime(data.updatedAt)}</div>
            </div>
            {onOpenMaterial && (
              <button className="btn sm" onClick={() => onOpenMaterial(data)}>
                Xem tệp mới
              </button>
            )}
          </div>
        )}
        {side === "leader" && (data.status === "KEPT" || data.status === "FIXED") && (
          <div className="card stack">
            <Field label={data.status === "KEPT" ? "Trả lời giảng viên" : "Góp ý bổ sung"}>
              <textarea className="textarea" value={text} onChange={(e) => setText(e.target.value)} />
            </Field>
            <div className="row wrap">
              <button className="btn" disabled={busy || !text.trim()} onClick={() => act(() => feedbackApi.reply(id, text), "Đã gửi, góp ý được mở lại cho giảng viên")}>
                {data.status === "KEPT" ? "Gửi trả lời" : "Gửi góp ý bổ sung"}
              </button>
              <button className="btn primary" disabled={busy} onClick={() => act(() => feedbackApi.close(id), "Đã xác nhận, góp ý đã đóng")}>
                <CheckCircle2 size={15} /> {data.status === "KEPT" ? "Đồng ý, đóng góp ý" : "Xác nhận đã ổn"}
              </button>
            </div>
          </div>
        )}
        {side === "leader" && data.status === "OPEN" && (
          <div className="card stack">
            <div className="small muted">
              Lần nhắc gần nhất: {data.lastRemindedAt ? dateTime(data.lastRemindedAt) : "Chưa nhắc"}
            </div>
            {!data.seenByLecturerAt ? (
              <p className="muted">
                {data.canRemind
                  ? "Giảng viên chưa mở góp ý này sau hơn 24 giờ. Bạn có thể nhắc giảng viên, tối đa một lần mỗi 24 giờ."
                  : "Giảng viên chưa mở góp ý. Bạn có thể nhắc khi góp ý đã gửi quá 24 giờ, tối đa một lần mỗi 24 giờ."}
              </p>
            ) : (
              <p className="muted">Giảng viên đã xem góp ý, đang chờ giảng viên xử lý.</p>
            )}
            <button className="btn" style={{ alignSelf: "flex-start" }} disabled={busy || !data.canRemind} onClick={() => act(() => feedbackApi.remind(id), "Đã nhắc giảng viên")}>
              <BellRing size={15} /> Nhắc giảng viên
            </button>
          </div>
        )}
        {side === "leader" && data.status === "CLOSED" && (
          <div className="notice green row between">
            <span>Đã xác nhận, góp ý đã đóng.</span>
            <button className="btn sm" disabled={busy} onClick={() => act(() => feedbackApi.reopen(id), "Đã mở lại góp ý")}>
              Mở lại góp ý
            </button>
          </div>
        )}
      </div>
    </Drawer>
  );
}

export async function openRevised(name: string, slideUrl?: string, refs: { id: string; fileName?: string }[] = []) {
  const ref = refs.find((r) => r.fileName === name);
  if (ref) return openFile(`/api/files/references/${ref.id}`, name);
  if (slideUrl) return openFile(slideUrl, name);
}
