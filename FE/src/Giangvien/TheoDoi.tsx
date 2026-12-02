import { useState } from "react";
import { useSearchParams } from "react-router-dom";
import { BellRing, BookOpenCheck, Download, Radio, Search, TriangleAlert, Users } from "lucide-react";
import { lecturerApi } from "../api/endpoints";
import type { GradebookView, Metric, TrackingView } from "../api/types";
import { ResultsBody } from "../Sinhvien/KetQua";
import { download } from "../shared/excel";
import { Drawer, Empty, Loading, Progress, Tabs, useAction, useLoad } from "../shared/UI";
import { lastAccess, num } from "../shared/format";

type Tab = "overview" | "grades";

/** Theo dõi học tập và bảng điểm (mục 3.8, Hình 42 – 43). */
export function TheoDoi() {
  const [params, setParams] = useSearchParams();
  const courses = useLoad(() => lecturerApi.courses({ status: "ALL" }), []);
  const courseId = params.get("khoa") ?? (courses.data?.find((c) => c.status === "ONGOING") ?? courses.data?.[0])?.id;
  const [tab, setTab] = useState<Tab>("overview");
  if (!courses.data) return <Loading error={courses.error} />;
  if (!courseId) return <Empty title="Bạn chưa được phân công khóa học nào" />;
  return (
    <>
      <div className="page-head">
        <h1>Theo dõi & bảng điểm</h1>
        <select className="select" style={{ width: 320 }} value={courseId} onChange={(e) => setParams({ khoa: e.target.value })} aria-label="Khóa học">
          {courses.data.map((c) => (
            <option key={c.id} value={c.id}>
              {c.code} · {c.name}
            </option>
          ))}
        </select>
      </div>
      <Tabs<Tab>
        value={tab}
        onChange={setTab}
        tabs={[
          { key: "overview", label: "Tổng quan" },
          { key: "grades", label: "Bảng điểm" },
        ]}
      />
      {tab === "overview" && <Overview courseId={courseId} />}
      {tab === "grades" && <Gradebook courseId={courseId} />}
    </>
  );
}

function MetricCard({ icon, title, metric }: { icon: React.ReactNode; title: string; metric: Metric }) {
  return (
    <div className="card stat">
      <span className="label row">
        {icon} {title}
      </span>
      <span className="value">{metric.percent}%</span>
      <Progress value={metric.percent} />
      <span className="small muted">
        {metric.done} / {metric.total} {metric.label}
      </span>
    </div>
  );
}

function Overview({ courseId }: { courseId: string }) {
  const { data, error } = useLoad<TrackingView>(() => lecturerApi.tracking(courseId), [courseId]);
  const { run, busy } = useAction();
  if (!data) return <Loading error={error} />;
  const remind = (ids: string[]) => run(() => lecturerApi.remind(courseId, ids).then((r) => r), `Đã gửi nhắc học tới ${ids.length} sinh viên`);
  return (
    <>
      <div className="grid-4">
        <MetricCard icon={<BookOpenCheck size={15} />} title="Chuẩn bị trước giờ học" metric={data.preparation} />
        <MetricCard icon={<Radio size={15} />} title="Phiên trên lớp" metric={data.live} />
        <MetricCard icon={<Users size={15} />} title="Bài tập sau giờ học" metric={data.postClass} />
        <div className="card stat" style={{ background: data.attention.length ? "var(--red-soft)" : undefined }}>
          <span className="label row">
            <TriangleAlert size={15} /> Cần chú ý
          </span>
          <span className="value">{data.attention.length}</span>
          <span className="small muted">sinh viên</span>
        </div>
      </div>
      <div className="section-title row between">
        <h2>Sinh viên cần chú ý</h2>
        {data.attention.length > 0 && (
          <button className="btn" disabled={busy} onClick={() => remind(data.attention.map((a) => a.studentId))}>
            <BellRing size={15} /> Nhắc {data.attention.length} sinh viên
          </button>
        )}
      </div>
      <div className="card flat">
        {data.attention.length === 0 ? (
          <Empty title="Không có sinh viên nào cần chú ý" />
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Sinh viên</th>
                <th>Lý do</th>
                <th style={{ width: 200 }}>Tiến độ học</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {data.attention.map((a) => (
                <tr key={a.studentId}>
                  <td>
                    <div className="strong">{a.name}</div>
                    <div className="small muted">{a.studentId}</div>
                  </td>
                  <td>{a.reason}</td>
                  <td>
                    <div className="row">
                      <div className="grow">
                        <Progress value={a.progress} />
                      </div>
                      <span className="small">{a.progress}%</span>
                    </div>
                  </td>
                  <td>
                    <button className="btn sm" disabled={busy} onClick={() => remind([a.studentId])}>
                      Nhắc học
                    </button>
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

function Gradebook({ courseId }: { courseId: string }) {
  const { data, error } = useLoad<GradebookView>(() => lecturerApi.gradebook(courseId), [courseId]);
  const [q, setQ] = useState("");
  const [detailed, setDetailed] = useState(false);
  const [student, setStudent] = useState<string>();
  if (!data) return <Loading error={error} />;
  const rows = data.rows.filter((r) => !q || `${r.studentId} ${r.name}`.toLowerCase().includes(q.toLowerCase()));
  const exportExcel = () =>
    download(
      `bang-diem-${data.courseCode}.xlsx`,
      "Bảng điểm",
      ["MSSV", "Họ và tên", "Email", "Điểm tự học", "TB bài tập", "Đúng trên lớp (%)", ...data.columns.map((c) => c.title)],
      data.rows.map((r) => [
        r.studentId,
        r.name,
        r.email,
        r.selfStudy,
        r.averageScore,
        r.liveCorrectRate,
        ...r.scores.map((s) => (s === null || s === undefined ? "Chưa nộp" : s)),
      ]),
    );
  return (
    <>
      <div className="filters">
        <div className="search">
          <Search size={15} />
          <input className="input" placeholder="Tìm tên hoặc MSSV" value={q} onChange={(e) => setQ(e.target.value)} />
        </div>
        <button className="btn" onClick={() => setDetailed((d) => !d)}>
          {detailed ? "Ẩn điểm từng bài" : "Hiện điểm từng bài"}
        </button>
        <button className="btn primary" onClick={exportExcel}>
          <Download size={15} /> Xuất Excel
        </button>
        <span className="muted" style={{ marginLeft: "auto" }}>
          {data.rows.length} sinh viên
        </span>
      </div>
      <div className="card flat table-wrap">
        <table className="table">
          <thead>
            <tr>
              <th>Sinh viên</th>
              <th>Điểm tự học</th>
              <th>TB bài tập</th>
              <th>Đúng trên lớp</th>
              {detailed && data.columns.map((c) => <th key={c.lessonId}>{c.title}</th>)}
              <th>Truy cập gần nhất</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.studentId} className="click" onClick={() => setStudent(r.studentId)}>
                <td>
                  <div className="strong">{r.name}</div>
                  <div className="small muted">{r.studentId}</div>
                </td>
                <td>{num(r.selfStudy, 1)}</td>
                <td>{r.averageScore === undefined ? "–" : num(r.averageScore, 1)}</td>
                <td>{r.liveCorrectRate === undefined ? "–" : `${r.liveCorrectRate}%`}</td>
                {detailed &&
                  r.scores.map((s, i) => (
                    <td key={i}>{s === null || s === undefined ? <span className="muted">Chưa nộp</span> : num(s, 1)}</td>
                  ))}
                <td>{lastAccess(r.lastAccess)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {student && <StudentDrawer courseId={courseId} studentId={student} onClose={() => setStudent(undefined)} />}
    </>
  );
}

function StudentDrawer({ courseId, studentId, onClose }: { courseId: string; studentId: string; onClose: () => void }) {
  const { data, error } = useLoad(() => lecturerApi.student(courseId, studentId), [courseId, studentId]);
  return (
    <Drawer title="Chi tiết sinh viên" onClose={onClose} wide>
      {!data ? (
        <Loading error={error} />
      ) : (
        <>
          <div className="mb">
            <h2>{data.student.name}</h2>
            <div className="muted">
              {data.student.id} · {data.student.email}
            </div>
          </div>
          <ResultsBody data={data.results} />
        </>
      )}
    </Drawer>
  );
}
