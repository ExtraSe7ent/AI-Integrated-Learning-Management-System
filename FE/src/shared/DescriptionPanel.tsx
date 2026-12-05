import { useMemo } from "react";
import { BookOpen, Clock } from "lucide-react";
import type { SlidePageDesc, VideoChapterDesc } from "../api/types";

function formatTime(seconds: number): string {
  const m = Math.floor(seconds / 60);
  const s = seconds % 60;
  return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
}

export function SlideDescriptionPanel({
  summary,
  pages,
  currentPage,
  totalPages,
}: {
  summary?: string;
  pages?: SlidePageDesc[];
  currentPage: number;
  totalPages: number;
}) {
  const current = pages?.find((p) => p.page === currentPage);
  const hasSummary = summary && summary.trim().length > 0;
  const hasPages = pages && pages.length > 0;
  if (!hasSummary && !hasPages) return null;

  return (
    <div className="desc-panel">
      <div className="desc-panel-head">
        <BookOpen size={16} />
        <span className="strong">Mô tả slide</span>
      </div>
      {hasSummary && (
        <div className="desc-section">
          <div className="desc-label">Tóm tắt chung</div>
          <div className="desc-body">{summary}</div>
        </div>
      )}
      {hasPages && (
        <div className="desc-section">
          <div className="desc-label">
            Trang {currentPage}/{totalPages}
            {current?.title && <> · {current.title}</>}
          </div>
          {current ? (
            <div className="desc-body">
              {current.content && (
                <div>
                  <div className="desc-sub">Nội dung</div>
                  <p>{current.content}</p>
                </div>
              )}
              {current.example && (
                <div className="mt-s">
                  <div className="desc-sub">Ví dụ</div>
                  <p className="desc-example">{current.example}</p>
                </div>
              )}
            </div>
          ) : (
            <div className="desc-body muted">Chưa có mô tả cho trang này.</div>
          )}
        </div>
      )}
    </div>
  );
}

export function VideoDescriptionPanel({
  summary,
  chapters,
  currentSeconds,
}: {
  summary?: string;
  chapters?: VideoChapterDesc[];
  currentSeconds: number;
}) {
  const hasSummary = summary && summary.trim().length > 0;
  const hasChapters = chapters && chapters.length > 0;
  if (!hasSummary && !hasChapters) return null;

  const currentChapter = useMemo(() => {
    if (!chapters || chapters.length === 0) return undefined;
    const sorted = [...chapters].sort((a, b) => a.startSeconds - b.startSeconds);
    let found = sorted[0];
    for (const ch of sorted) {
      if (ch.startSeconds <= currentSeconds) found = ch;
      else break;
    }
    return found;
  }, [chapters, currentSeconds]);

  return (
    <div className="desc-panel">
      <div className="desc-panel-head">
        <BookOpen size={16} />
        <span className="strong">Mô tả video</span>
      </div>
      {hasSummary && (
        <div className="desc-section">
          <div className="desc-label">Tóm tắt chung</div>
          <div className="desc-body">{summary}</div>
        </div>
      )}
      {hasChapters && (
        <div className="desc-section">
          <div className="desc-chapters">
            {chapters!.map((ch, i) => {
              const active = currentChapter === ch;
              return (
                <div key={i} className={`desc-chapter ${active ? "active" : ""}`}>
                  <div className="desc-chapter-head">
                    <Clock size={13} />
                    <span className="desc-chapter-time">{formatTime(ch.startSeconds)}</span>
                    {ch.title && <span className="strong">{ch.title}</span>}
                  </div>
                  {active && ch.content && <div className="desc-chapter-body">{ch.content}</div>}
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}
