import { useState } from "react";
import { Link } from "react-router-dom";
import { BellRing, History, ScanSearch } from "lucide-react";
import { reminderApi } from "../api/endpoints";
import type { DueReminder } from "../api/types";
import { Empty, Loading, useAction, useLoad } from "../shared/UI";
import { dateTime } from "../shared/format";

/** Nhắc hạn học tập (Figma 06 · 08): quét hạn trong 24 giờ, xem trước email, ghi nhận nhắc. */
export function NhacHan() {
  const { data, error, reload } = useLoad(() => reminderApi.due(), []);
  const [preview, setPreview] = useState<DueReminder>();
  const [mailNote, setMailNote] = useState<string>();
  const { run, busy } = useAction();
  const shown = preview ?? data?.[0];

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Nhắc hạn học tập</h1>
          <p>Kiểm tra phiên tự học và bài tập còn dưới 24 giờ. Gửi email thật cần cấu hình máy chủ email.</p>
        </div>
        <Link className="btn" to="/admin/nhac-han/nhat-ky">
          <History size={18} /> Nhật ký nhắc hạn
        </Link>
      </div>
      <button className="btn primary mb" disabled={busy} onClick={() => reload()}>
        <ScanSearch size={18} /> Quét hạn trong 24 giờ
      </button>
      {!data ? (
        <Loading error={error} />
      ) : (
        <>
          <div className="card section-card">
            <h2>Danh sách cần nhắc</h2>
            {data.length === 0 ? (
              <Empty title="Không có hạn nào trong 24 giờ tới">Mọi sinh viên đã nộp hoặc chưa có bài sắp đóng.</Empty>
            ) : (
              <table className="table">
                <thead>
                  <tr>
                    <th>Sinh viên / Khóa</th>
                    <th>Nội dung</th>
                    <th>Hạn nộp</th>
                    <th>Tiến độ</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {data.map((d) => (
                    <tr key={d.studentId + d.lessonId + d.phase} className={shown === d ? "selected" : ""}>
                      <td>
                        <div className="cell-strong">{d.studentName}</div>
                        <div className="small-13 muted">{d.courseCode}</div>
                      </td>
                      <td>{d.title}</td>
                      <td>{dateTime(d.deadline)}</td>
                      <td>{d.reminded ? <span className="tag green">Đã nhắc</span> : d.progress}</td>
                      <td style={{ textAlign: "right" }}>
                        <button className="link" onClick={() => setPreview(d)}>
                          Xem email
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
          {shown && (
            <div className="card section-card mt">
              <h2>Xem trước email</h2>
              <div className="email-preview">
                <div>Gửi đến: {shown.studentEmail ?? "Chưa có email"}</div>
                <div>Tiêu đề: {shown.emailSubject}</div>
                <p>{shown.emailBody}</p>
              </div>
              {mailNote && <div className="notice green mt">{mailNote}</div>}
              <button
                className="btn primary mt"
                disabled={busy}
                onClick={async () => {
                  const result = await run(() => reminderApi.send());
                  if (result) {
                    setMailNote(
                      `Đã nhắc ${result.students} sinh viên: ${result.recorded} thông báo trong hệ thống, ` +
                        (result.mailConfigured ? `${result.emailed} email đã gửi.` : "email được ghi nhận mô phỏng (chưa cấu hình máy chủ email)."),
                    );
                    setPreview(undefined);
                    reload();
                  }
                }}
              >
                <BellRing size={18} /> Ghi nhận nhắc cho {data.filter((d) => !d.reminded).length || data.length} sinh viên
              </button>
            </div>
          )}
        </>
      )}
    </>
  );
}

const CHANNEL = { SYSTEM: "Trong hệ thống", EMAIL: "Email" } as const;
const STATUS = { RECORDED: "Đã ghi nhận", SENT: "Đã gửi", SIMULATED: "Mô phỏng · Chưa gửi" } as const;

/** Nhật ký nhắc hạn (Figma 06 · 09). */
export function NhatKyNhacHan() {
  const { data, error } = useLoad(() => reminderApi.log(), []);
  return (
    <>
      <div className="crumbs">
        <Link to="/admin/nhac-han">Nhắc hạn học tập</Link> <span>›</span> <span className="here">Nhật ký</span>
      </div>
      <div className="page-head">
        <div>
          <h1>Nhật ký nhắc hạn</h1>
          <p>Mỗi sinh viên và hạn nộp chỉ có một bản ghi cho mỗi kênh.</p>
        </div>
      </div>
      {!data ? (
        <Loading error={error} />
      ) : (
        <div className="card section-card">
          <h2>Lịch sử</h2>
          {data.length === 0 ? (
            <Empty title="Chưa có lần nhắc nào" />
          ) : (
            <table className="table">
              <thead>
                <tr>
                  <th>Thời gian</th>
                  <th>Người nhận</th>
                  <th>Bài / Khóa</th>
                  <th>Kênh</th>
                  <th>Trạng thái</th>
                </tr>
              </thead>
              <tbody>
                {data.map((r) => (
                  <tr key={r.id}>
                    <td>{dateTime(r.createdAt)}</td>
                    <td>
                      <div className="cell-strong">{r.studentId}</div>
                      <div className="small-13 muted">{r.studentName}</div>
                    </td>
                    <td>
                      {r.lessonTitle} / {r.courseCode}
                    </td>
                    <td>{CHANNEL[r.channel]}</td>
                    <td>
                      <span className={`tag ${r.status === "SIMULATED" ? "amber" : "green"}`}>{STATUS[r.status]}</span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}
    </>
  );
}
