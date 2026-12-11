import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { CheckCircle2, ChevronRight, Search } from "lucide-react";
import { lecturerApi } from "../api/endpoints";
import type { AppealView } from "../api/types";
import { Empty, Field, Loading, StatusBadge, useAction, useLoad } from "../shared/UI";
import { dateTime, initials, letters, num } from "../shared/format";
import { TYPE_LABEL } from "../shared/Quiz";

type Filter = "ALL" | "PENDING" | "RESPONDED";

/** Danh sách yêu cầu phúc khảo (mục 3.9, Hình 44). */
export function PhucKhao() {
  const navigate = useNavigate();
  const [filter, setFilter] = useState<Filter>("ALL");
  const [course, setCourse] = useState("");
  const [q, setQ] = useState("");
  const { data, error } = useLoad(() => lecturerApi.appeals("ALL"), []);
  if (!data) return <Loading error={error} />;
  const courses = [...new Map(data.map((a) => [a.courseId, a.courseCode])).entries()];
  const scoped = data.filter(
    (a) => (!course || a.courseId === course) && (!q || `${a.studentName} ${a.studentId}`.toLowerCase().includes(q.trim().toLowerCase())),
  );
  const count = (f: Filter) => scoped.filter((a) => f === "ALL" || a.status === f).length;
  const rows = scoped.filter((a) => filter === "ALL" || a.status === filter);
  return (
    <>
      <div className="page-head">
        <h1>Yêu cầu phúc khảo</h1>
      </div>
      <div className="filters">
        <div className="pill-tabs" role="tablist">
          {(
            [
              ["ALL", "Tất cả"],
              ["PENDING", "Chờ xử lý"],
              ["RESPONDED", "Đã phản hồi"],
            ] as const
          ).map(([key, label]) => (
            <button key={key} role="tab" aria-selected={filter === key} className={filter === key ? "on" : ""} onClick={() => setFilter(key)}>
              {label} <span className="num">{count(key)}</span>
            </button>
          ))}
        </div>
        <span className="grow" />
        <select className="select" style={{ width: 240 }} value={course} onChange={(e) => setCourse(e.target.value)} aria-label="Khóa học">
          <option value="">Tất cả khóa học</option>
          {courses.map(([id, code]) => (
            <option key={id} value={id}>
              {code}
            </option>
          ))}
        </select>
        <div className="search" style={{ maxWidth: 240 }}>
          <Search size={16} />
          <input className="input" placeholder="Tìm tên hoặc MSSV" value={q} onChange={(e) => setQ(e.target.value)} />
        </div>
      </div>
      <div className="card flat">
        {rows.length === 0 ? (
          <Empty title="Chưa có yêu cầu phúc khảo nào cần xử lý" />
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Sinh viên</th>
                <th>Nội dung phúc khảo</th>
                <th>Gửi lúc</th>
                <th>Trạng thái</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {rows.map((a) => (
                <tr key={a.id} className="click" onClick={() => navigate(`/giang-vien/phuc-khao/${a.id}`)}>
                  <td>
                    <div className="person">
                      <span className="avatar">{initials(a.studentName)}</span>
                      <div>
                        <div className="name">{a.studentName}</div>
                        <div className="sub">{a.studentId}</div>
                      </div>
                    </div>
                  </td>
                  <td>
                    {a.lessonTitle.split(":")[0]} · Câu {a.questionNumber}
                  </td>
                  <td>{dateTime(a.createdAt)}</td>
                  <td>
                    <span className={`tag ${a.status === "PENDING" ? "red" : "green"}`}>{a.status === "PENDING" ? "Chờ xử lý" : "Đã phản hồi"}</span>
                  </td>
                  <td>
                    <span className="link underline">{a.status === "PENDING" ? "Chấm lại" : "Xem"}</span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </>
  );
}

/** Chi tiết yêu cầu phúc khảo: chấm lại và phản hồi (Hình 45). */
export function ChiTietPhucKhao() {
  const { id = "" } = useParams();
  const { data, setData, error } = useLoad(() => lecturerApi.appeal(id), [id]);
  const [points, setPoints] = useState("");
  const [response, setResponse] = useState("");
  const { run, busy } = useAction();
  if (!data) return <Loading error={error} />;
  const value = Number(points.replace(",", "."));
  const valid = points !== "" && !Number.isNaN(value) && value >= 0 && value <= (data.maxPoints ?? 0);
  const preview = valid ? (data.oldTotal ?? 0) - (data.oldPoints ?? 0) + value : undefined;

  return (
    <>
      <div className="crumbs">
        <Link to="/giang-vien/phuc-khao">Yêu cầu phúc khảo</Link> <ChevronRight size={13} /> {data.studentName}
      </div>
      <div className="page-head">
        <h1>Chi tiết yêu cầu phúc khảo</h1>
        <StatusBadge status={data.status} />
      </div>
      <div className="grid-2" style={{ gridTemplateColumns: "1.5fr 1fr", alignItems: "start" }}>
        <div className="stack">
          <div className="card">
            <div className="grid-2">
              <Info k="Sinh viên" v={`${data.studentName} · ${data.studentId}`} />
              <Info k="Khóa học" v={`${data.courseCode} · ${data.courseName}`} />
              <Info k="Bài học" v={data.lessonTitle} />
              <Info k="Bài tập" v={`Lượt ${data.attemptNumber} (chính thức)`} />
              <Info k="Câu phúc khảo" v={`Câu ${data.questionNumber} · ${TYPE_LABEL[data.questionType ?? "MCQ"]}`} />
              <Info k="Gửi lúc" v={dateTime(data.createdAt)} />
            </div>
          </div>
          <QuestionBox data={data} />
          {data.questionType === "ESSAY" && data.aiComment && (
            <div className="notice blue">
              <div>
                <div className="small strong">AI đã chấm {num(data.aiPoints)} / {num(data.maxPoints)}</div>
                {data.aiComment}
              </div>
            </div>
          )}
          <div className="card">
            <div className="small muted">Lời nhận xét của sinh viên</div>
            <div style={{ whiteSpace: "pre-wrap" }}>{data.reason}</div>
          </div>
        </div>
        <div className="card stack">
          <h3>Chấm lại & phản hồi</h3>
          {data.status === "PENDING" ? (
            <>
              <Field label={`Điểm mới (tối đa ${num(data.maxPoints)})`}>
                <input className="input" value={points} inputMode="decimal" onChange={(e) => setPoints(e.target.value)} />
              </Field>
              <div className="notice">
                Câu {data.questionNumber}: {num(data.oldPoints)} → {valid ? num(value) : "?"} / {num(data.maxPoints)}
                <br />
                Tổng điểm bài tập: {num(data.oldTotal)} → {preview === undefined ? "?" : num(preview)}
              </div>
              <Field label="Phản hồi cho sinh viên">
                <textarea className="textarea" value={response} onChange={(e) => setResponse(e.target.value)} />
              </Field>
              <button
                className="btn primary"
                disabled={busy || !valid || !response.trim()}
                onClick={async () => {
                  const result = await run(() => lecturerApi.respond(id, value, response), "Đã gửi phản hồi phúc khảo");
                  if (result) setData(result);
                }}
              >
                Gửi phản hồi
              </button>
            </>
          ) : (
            <>
              <div className="notice green">
                <CheckCircle2 size={16} /> Phản hồi đã gửi · {dateTime(data.respondedAt)} · {data.respondedByName}
              </div>
              <div>
                Câu {data.questionNumber}: {num(data.oldPoints)} → {num(data.newPoints)} / {num(data.maxPoints)}
              </div>
              <div>
                Tổng điểm: {num(data.oldTotal)} → {num(data.newTotal)}
              </div>
              <div className="bubble mine">{data.response}</div>
            </>
          )}
        </div>
      </div>
    </>
  );
}

function Info({ k, v }: { k: string; v: string }) {
  return (
    <div>
      <div className="small muted">{k}</div>
      <div className="strong">{v}</div>
    </div>
  );
}

function QuestionBox({ data }: { data: AppealView }) {
  const isChoice = data.questionType === "MCQ";
  return (
    <div className="card">
      <div className="small muted">Nội dung câu hỏi</div>
      <h3 className="mt-s">{data.questionContent}</h3>
      {isChoice ? (
        (data.questionOptions ?? []).map((o, i) => (
          <div
            key={i}
            className={`option ${data.correctAnswer[0] === String(i) ? "correct" : data.studentAnswer[0] === String(i) ? "wrong" : ""}`}
          >
            <span className="letter">{letters[i]}</span>
            {o}
          </div>
        ))
      ) : (
        <div className="stack mt">
          <div className="notice">
            <div>
              <div className="small muted">Bài làm của sinh viên</div>
              <div style={{ whiteSpace: "pre-wrap" }}>{data.studentAnswer.filter(Boolean).join(" | ") || "(Không trả lời)"}</div>
            </div>
          </div>
          <div className="notice green">
            <div>
              <div className="small">{data.questionType === "ESSAY" ? "Đáp án mẫu" : "Đáp án chấp nhận"}</div>
              {data.correctAnswer.join(" | ")}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
