import { useState } from "react";
import { studentApi } from "../api/endpoints";
import type { ResultsView } from "../api/types";
import { Empty, Loading, useLoad } from "../shared/UI";
import { num } from "../shared/format";

/** Kết quả học tập theo khóa học (mục 2.9, Hình 27). */
export function KetQua() {
  const [courseId, setCourseId] = useState<string>();
  const { data, error } = useLoad(() => studentApi.results(courseId), [courseId]);
  if (!data) return <Loading error={error} />;
  if (data.courses.length === 0) return <Empty title="Bạn chưa được thêm vào khóa học nào" />;
  return (
    <>
      <div className="page-head">
        <div>
          <h1>Kết quả học tập</h1>
          <p>
            {data.courseCode} · {data.courseName}
          </p>
        </div>
        <select className="select" style={{ width: 300 }} value={data.courseId} onChange={(e) => setCourseId(e.target.value)} aria-label="Khóa học">
          {data.courses.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name} · {c.code}
            </option>
          ))}
        </select>
      </div>
      <ResultsBody data={data} />
    </>
  );
}

export function ResultsBody({ data }: { data: ResultsView }) {
  return (
    <div className="results-body">
      <div className="results-stats">
        <ResultStat label="Phiên câu hỏi trên lớp" value={String(data.liveSessions)} unit="phiên" />
        <ResultStat label="Điểm trung bình bài tập" value={data.averageScore === undefined || data.averageScore === null ? "–" : num(data.averageScore, 1)} unit="/ 10" />
        <ResultStat label="Điểm tự học" value={num(data.selfStudyScore, 1)} unit="/ 10" />
      </div>
      <div className="card results-panel">
        <div className="results-panel-head">
          <h2>Điểm bài tập {data.trend.length > 1 ? `${data.trend.length} bài gần nhất` : "gần nhất"}</h2>
          <div className="chart-legend">
            <span>
              <i className="swatch mine" /> Điểm của bạn
            </span>
            <span>
              <i className="swatch avg" /> Trung bình lớp
            </span>
          </div>
        </div>
        {data.trend.length === 0 ? <Empty title="Chưa có bài tập nào được chấm" /> : <TrendChart points={data.trend} />}
      </div>
      <div className="results-tables">
        <div className="card results-panel">
          <h2>Bài tập và điểm</h2>
          <div className="mini-table">
            <div className="mini-head">
              <span>Bài tập</span>
              <span className="mini-cell">Điểm /10</span>
            </div>
            {data.assignments.length === 0 && <div className="mini-row muted">Chưa có bài tập</div>}
            {data.assignments.map((a) => (
              <div className="mini-row" key={a.lessonId}>
                <span>{a.title}</span>
                <span className="mini-cell strong" title={a.status}>
                  {a.score === undefined || a.score === null ? <span className="muted small-13">{a.status}</span> : num(a.score, 1)}
                </span>
              </div>
            ))}
          </div>
        </div>
        <div className="card results-panel">
          <h2>Bài tự học</h2>
          <div className="mini-table">
            <div className="mini-head">
              <span>Bài tự học</span>
              <span className="mini-cell">Trạng thái</span>
            </div>
            {data.selfStudy.map((s) => (
              <div className="mini-row" key={s.lessonId}>
                <span>{s.title}</span>
                <span className="mini-cell">
                  <span className={`pill ${s.status === "Hoàn thành" ? "green" : s.status === "Đang học" ? "red" : "gray"}`}>{s.status}</span>
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

function ResultStat({ label, value, unit }: { label: string; value: string; unit: string }) {
  return (
    <div className="card result-stat">
      <span className="label">{label}</span>
      <span className="value">
        <b>{value}</b> {unit}
      </span>
    </div>
  );
}

/** Biểu đồ đường "Điểm của bạn" và "Trung bình lớp" (Figma 02 · 10). Vẽ bằng SVG, không cần thư viện. */
function TrendChart({ points }: { points: ResultsView["trend"] }) {
  const W = 1086;
  const H = 240;
  const left = 40;
  const right = 24;
  const top = 12;
  const bottom = 40;
  const x = (i: number) => left + (points.length === 1 ? (W - left - right) / 2 : (i * (W - left - right)) / (points.length - 1));
  const y = (v: number) => top + ((10 - v) * (H - top - bottom)) / 10;
  const line = (pick: (p: ResultsView["trend"][number]) => number | undefined | null) =>
    points
      .map((p, i) => [i, pick(p)] as const)
      .filter(([, v]) => v !== undefined && v !== null)
      .map(([i, v], k) => `${k === 0 ? "M" : "L"}${x(i)},${y(v as number)}`)
      .join(" ");
  const last = points.length - 1;
  const lastMine = points[last].score;
  return (
    <svg className="trend-chart" viewBox={`0 0 ${W} ${H}`} role="img" aria-label="Biểu đồ điểm bài tập">
      {[0, 2, 4, 6, 8, 10].map((v) => (
        <g key={v}>
          <line x1={left} x2={W - right} y1={y(v)} y2={y(v)} className="grid" />
          <text x={left - 12} y={y(v) + 4} textAnchor="end">
            {v}
          </text>
        </g>
      ))}
      {points.map((p, i) => (
        <text key={p.lessonId} x={x(i)} y={H - 12} textAnchor="middle" className={i === last ? "now" : ""}>
          {p.label}
          {i === last ? " · mới nhất" : ""}
        </text>
      ))}
      <path d={line((p) => p.average)} className="avg" />
      <path d={line((p) => p.score)} className="mine" />
      {points.map((p, i) =>
        p.score === undefined || p.score === null ? null : <circle key={p.lessonId} cx={x(i)} cy={y(p.score)} r={i === last ? 6 : 4} className="dot" />,
      )}
      {lastMine !== undefined && lastMine !== null && (
        <g transform={`translate(${x(last)}, ${y(lastMine) - 22})`}>
          <rect x={-18} y={-10} width={36} height={20} rx={8} className="tip" />
          <text y={4} textAnchor="middle" className="tip-text">
            {num(lastMine, 1)}
          </text>
        </g>
      )}
    </svg>
  );
}
