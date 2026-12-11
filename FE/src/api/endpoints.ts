import { api, upload } from "./client";
import type * as T from "./types";

const q = (params: Record<string, string | number | boolean | undefined>) => {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== "") search.set(k, String(v));
  });
  const text = search.toString();
  return text ? `?${text}` : "";
};

/** Tài khoản chung (mục 1.1 – 1.4). */
export const authApi = {
  login: (username: string, password: string) =>
    api<{ token: string; account: T.Account }>("/api/auth/login", { body: { username, password } }),
  me: () => api<T.Account>("/api/auth/me"),
  changePassword: (newPassword: string, confirmPassword: string, oldPassword?: string) =>
    api<T.Account>("/api/auth/change-password", { body: { oldPassword, newPassword, confirmPassword } }),
  notifications: () => api<T.NotificationList>("/api/notifications"),
  readAll: () => api("/api/notifications/read-all", { method: "POST" }),
  read: (id: string) => api(`/api/notifications/${id}/read`, { method: "POST" }),
};

/** Sinh viên (mục 2.1 – 2.9). */
export const studentApi = {
  overview: () => api<T.StudentOverview>("/api/student/overview"),
  courses: (params: { q?: string; status?: string; semester?: string }) => api<T.CourseCard[]>(`/api/student/courses${q(params)}`),
  outline: (courseId: string) => api<T.CourseOutline>(`/api/student/courses/${courseId}/outline`),
  lesson: (lessonId: string) => api<T.StudentLesson>(`/api/student/lessons/${lessonId}`),
  slideProgress: (lessonId: string, page: number) =>
    api<T.ProgressResult>(`/api/student/lessons/${lessonId}/slide-progress`, { body: { page } }),
  openReference: (id: string) => api(`/api/student/references/${id}/open`, { method: "POST" }),
  videoProgress: (id: string, body: { positionSeconds: number; durationSeconds?: number; ended: boolean }) =>
    api<T.WatchInfo>(`/api/student/references/${id}/video-progress`, { body }),
  preClass: (lessonId: string) => api<T.PreClassView>(`/api/student/lessons/${lessonId}/pre-class`),
  savePre: (lessonId: string, answers: T.Answers) =>
    api<T.PreClassView>(`/api/student/lessons/${lessonId}/pre-class/answers`, { method: "PUT", body: { answers } }),
  submitPre: (lessonId: string) => api<T.PreClassView>(`/api/student/lessons/${lessonId}/pre-class/submit`, { method: "POST" }),
  postClass: (lessonId: string) => api<T.PostClassView>(`/api/student/lessons/${lessonId}/post-class`),
  startPost: (lessonId: string) => api<T.AttemptView>(`/api/student/lessons/${lessonId}/post-class/attempts`, { method: "POST" }),
  attempt: (id: string) => api<T.AttemptView>(`/api/student/attempts/${id}`),
  saveAnswers: (id: string, answers: T.Answers) =>
    api<T.AttemptView>(`/api/student/attempts/${id}/answers`, { method: "PUT", body: { answers } }),
  submit: (id: string) => api<T.AttemptView>(`/api/student/attempts/${id}/submit`, { method: "POST" }),
  appeal: (attemptId: string, questionId: string, reason: string) =>
    api<T.AppealView>(`/api/student/attempts/${attemptId}/appeals`, { body: { questionId, reason } }),
  appealDetail: (id: string) => api<T.AppealView>(`/api/student/appeals/${id}`),
  results: (courseId?: string) => api<T.ResultsView>(`/api/student/results${q({ courseId })}`),
};

/** Bài học, câu hỏi, góp ý: giảng viên và trưởng nhóm HP (mục 3.3 – 3.6, 3.10, 4.3, 4.4). */
export const lessonApi = {
  list: (courseId: string) => api<T.LessonItem[]>(`/api/courses/${courseId}/lessons`),
  create: (courseId: string, title: string) => api<T.LessonItem>(`/api/courses/${courseId}/lessons`, { body: { title } }),
  reorder: (courseId: string, lessonIds: string[]) =>
    api<T.LessonItem[]>(`/api/courses/${courseId}/lessons/order`, { method: "PUT", body: { lessonIds } }),
  detail: (id: string) => api<T.LessonDetail>(`/api/lessons/${id}`),
  rename: (id: string, title: string) => api<T.LessonItem>(`/api/lessons/${id}`, { method: "PUT", body: { title } }),
  uploadSlide: (id: string, file: File) => {
    const form = new FormData();
    form.append("file", file);
    return api<T.LessonDetail>(`/api/lessons/${id}/slide`, { form });
  },
  addFile: (id: string, file: File) => {
    const form = new FormData();
    form.append("file", file);
    return api<T.ReferenceView>(`/api/lessons/${id}/references`, { form });
  },
  addLink: (id: string, title: string, url: string) => api<T.ReferenceView>(`/api/lessons/${id}/references/link`, { body: { title, url } }),
  deleteReference: (refId: string) => api(`/api/references/${refId}`, { method: "DELETE" }),
  lookupVideo: (url: string) => api<T.VideoLookup>(`/api/videos/lookup${q({ url })}`),
  addVideoLink: (id: string, body: { url: string; title: string; description?: string; durationSeconds?: number }) =>
    api<T.ReferenceView>(`/api/lessons/${id}/references/video`, { body }),
  /** Tải video lên kèm tiến độ phần trăm; abort() để "Hủy tải". */
  uploadVideo: (id: string, file: File, title: string, onProgress: (loaded: number, total: number) => void) => {
    const form = new FormData();
    form.append("file", file);
    form.append("title", title);
    return upload<T.ReferenceView>(`/api/lessons/${id}/references/video-upload`, form, onProgress);
  },
  reuploadVideo: (refId: string, file: File, onProgress: (loaded: number, total: number) => void) => {
    const form = new FormData();
    form.append("file", file);
    return upload<T.ReferenceView>(`/api/references/${refId}/video-file`, form, onProgress);
  },
  updateReference: (refId: string, title: string, description?: string) =>
    api<T.ReferenceView>(`/api/references/${refId}`, { method: "PUT", body: { title, description } }),
  students: (id: string) => api<T.LessonStudentRow[]>(`/api/lessons/${id}/students`),
  publish: (id: string) => api<T.LessonDetail>(`/api/lessons/${id}/publish`, { method: "POST" }),
  pending: (id: string) => api<T.PendingChanges>(`/api/lessons/${id}/pending-changes`),
  apply: (id: string) => api<T.LessonDetail>(`/api/lessons/${id}/apply-changes`, { method: "POST" }),
  discard: (id: string) => api<T.LessonDetail>(`/api/lessons/${id}/discard-changes`, { method: "POST" }),
  previewOutline: (id: string) => api<T.CourseOutline>(`/api/lessons/${id}/preview/outline`),
  previewLesson: (id: string) => api<T.StudentLesson>(`/api/lessons/${id}/preview`),
  questions: (id: string) => api<T.QuestionGroups>(`/api/lessons/${id}/questions`),
  createQuestion: (id: string, body: T.QuestionRequest) => api<T.QuestionView>(`/api/lessons/${id}/questions`, { body }),
  updateQuestion: (questionId: string, body: T.QuestionRequest) =>
    api<T.QuestionView>(`/api/questions/${questionId}`, { method: "PUT", body }),
  deleteQuestion: (questionId: string) => api(`/api/questions/${questionId}`, { method: "DELETE" }),
  schedule: (id: string, body: { phase: string; openAt?: string; closeAt?: string; title?: string; durationMinutes?: number }) =>
    api<T.PhaseSettings>(`/api/lessons/${id}/schedule`, { method: "PUT", body }),
  suggest: (id: string, phase: string, type: string, count: number) =>
    api<T.QuestionView[]>(`/api/lessons/${id}/questions/ai-suggestions`, { body: { phase, type, count } }),
  feedback: (id: string) => api<T.FeedbackView[]>(`/api/lessons/${id}/feedback`),
  sendFeedback: (id: string, body: { targetType: string; targetId?: string; targetLabel: string; content: string }) =>
    api<T.FeedbackView>(`/api/lessons/${id}/feedback`, { body }),
  getSlideDescription: (id: string) =>
    api<{ slideDescription?: string; pages: T.SlidePageDesc[] }>(`/api/lessons/${id}/slide-description`),
  updateSlideDescription: (id: string, body: { slideDescription?: string; pages?: { page: number; title?: string; content?: string; example?: string }[] }) =>
    api<{ slideDescription?: string; pages: T.SlidePageDesc[] }>(`/api/lessons/${id}/slide-description`, { method: "PUT", body }),
  generateSlideDescription: (id: string) =>
    api<{ slideDescription?: string; pages: T.SlidePageDesc[] }>(`/api/lessons/${id}/slide-description/ai-generate`, { method: "POST" }),
  getVideoChapters: (refId: string) =>
    api<{ id: string; startSeconds: number; title?: string; content?: string }[]>(`/api/references/${refId}/chapters`),
  getVideoDescription: (refId: string) => api<T.VideoDescription>(`/api/references/${refId}/video-description`),
  updateVideoDescription: (refId: string, body: { summary?: string; chapters: T.VideoPartInput[] }) =>
    api<T.VideoDescription>(`/api/references/${refId}/video-description`, { method: "PUT", body }),
  generateVideoDescription: (refId: string) =>
    api<T.VideoDescription>(`/api/references/${refId}/video-description/ai-generate`, { method: "POST" }),
};

export const feedbackApi = {
  box: (courseId: string, tab: string) => api<T.FeedbackBox>(`/api/courses/${courseId}/feedback${q({ tab })}`),
  get: (id: string) => api<T.FeedbackView>(`/api/feedback/${id}`),
  keep: (id: string, content: string) => api<T.FeedbackView>(`/api/feedback/${id}/keep`, { body: { content } }),
  fixed: (id: string, revisedFileName: string, note: string) =>
    api<T.FeedbackView>(`/api/feedback/${id}/fixed`, { body: { revisedFileName, note } }),
  reply: (id: string, content: string) => api<T.FeedbackView>(`/api/feedback/${id}/reply`, { body: { content } }),
  close: (id: string) => api<T.FeedbackView>(`/api/feedback/${id}/close`, { method: "POST" }),
  reopen: (id: string, content?: string) =>
    api<T.FeedbackView>(`/api/feedback/${id}/reopen`, content ? { body: { content } } : { method: "POST" }),
  remind: (id: string) => api<T.FeedbackView>(`/api/feedback/${id}/remind`, { method: "POST" }),
};

/** Giảng viên: tổng quan, khóa giảng dạy, theo dõi, bảng điểm, phúc khảo (mục 3.1, 3.2, 3.8, 3.9). */
export const lecturerApi = {
  overview: () => api<T.LecturerOverview>("/api/lecturer/overview"),
  courses: (params: { q?: string; status?: string; semester?: string }) => api<T.CourseCard[]>(`/api/lecturer/courses${q(params)}`),
  tracking: (courseId: string) => api<T.TrackingView>(`/api/lecturer/courses/${courseId}/tracking`),
  remind: (courseId: string, studentIds: string[]) =>
    api<T.CountResult>(`/api/lecturer/courses/${courseId}/remind`, { body: { studentIds } }),
  gradebook: (courseId: string) => api<T.GradebookView>(`/api/lecturer/courses/${courseId}/gradebook`),
  student: (courseId: string, studentId: string) => api<T.StudentDetail>(`/api/lecturer/courses/${courseId}/students/${studentId}`),
  attempt: (attemptId: string) => api<T.AttemptView>(`/api/lecturer/attempts/${attemptId}`),
  appeals: (status?: string) => api<T.AppealView[]>(`/api/lecturer/appeals${q({ status })}`),
  pendingAppeals: () => api<number>("/api/lecturer/appeals/pending-count"),
  appeal: (id: string) => api<T.AppealView>(`/api/lecturer/appeals/${id}`),
  respond: (id: string, newPoints: number, response: string) =>
    api<T.AppealView>(`/api/lecturer/appeals/${id}/respond`, { body: { newPoints, response } }),
};

/** Hỏi trên lớp (mục 2.8, 3.7). */
export const liveApi = {
  sessions: (params: { courseId?: string; from?: string; to?: string }) => api<T.LiveSessionRow[]>(`/api/live/sessions${q(params)}`),
  create: (body: { courseId: string; lessonId: string; title?: string; questions: Omit<T.LiveQuestionView, "id" | "number">[] }) =>
    api<T.LiveHostView>("/api/live/sessions", { body }),
  host: (id: string) => api<T.LiveHostView>(`/api/live/sessions/${id}/host`),
  start: (id: string) => api<T.LiveHostView>(`/api/live/sessions/${id}/start`, { method: "POST" }),
  end: (id: string) => api<T.LiveHostView>(`/api/live/sessions/${id}/end`, { method: "POST" }),
  results: (id: string) => api<T.LiveResultView>(`/api/live/sessions/${id}/results`),
  suggest: (lessonId: string, count: number) => api<T.LiveQuestionView[]>("/api/live/ai-suggestions", { body: { lessonId, count } }),
  join: (code: string) => api<{ sessionId: string }>("/api/live/join", { body: { code } }),
  state: (id: string) => api<T.StudentLiveView>(`/api/live/sessions/${id}/state`),
  answer: (id: string, questionId: string, answer: string[]) =>
    api<T.StudentLiveView>(`/api/live/sessions/${id}/answers`, { body: { questionId, answer } }),
};

/** Trưởng nhóm học phần (mục 4.1, 4.2). */
export const leaderApi = {
  overview: () => api<T.LeaderOverview>("/api/leader/overview"),
  courses: (params: { q?: string; status?: string; semester?: string }) => api<T.CourseCard[]>(`/api/leader/courses${q(params)}`),
};

/** Trưởng khoa (mục 5.1 – 5.5). */
export const deanApi = {
  overview: (semester?: string) => api<T.DeanOverview>(`/api/dean/overview${q({ semester })}`),
  courses: (semester?: string, search?: string) => api<T.CourseCard[]>(`/api/dean/courses${q({ semester, q: search })}`),
  semesters: () => api<string[]>("/api/dean/semesters"),
  create: (body: { code: string; credits: number; semester: string; name: string; leaderId: string; lecturerId: string }) =>
    api<{ course: T.CourseCard; message: string }>("/api/dean/courses", { body }),
  detail: (id: string) => api<T.CourseDetail>(`/api/dean/courses/${id}`),
  lecturers: (search?: string) => api<T.PersonOption[]>(`/api/dean/lecturers${q({ q: search })}`),
  leaders: () => api<T.PersonOption[]>("/api/dean/leaders"),
  candidates: (id: string, search?: string) => api<T.PersonOption[]>(`/api/dean/courses/${id}/candidates${q({ q: search })}`),
  check: (id: string, rows: { row?: number; code: string }[]) => api<T.EnrollCheck>(`/api/dean/courses/${id}/students/check`, { body: { rows } }),
  add: (id: string, rows: { row?: number; code: string }[]) => api<T.CountResult>(`/api/dean/courses/${id}/students`, { body: { rows } }),
  remove: (id: string, codes: string[]) => api<T.CountResult>(`/api/dean/courses/${id}/students/remove`, { body: { codes } }),
};

/** Kết nối agent AI qua MCP (giảng viên, trưởng nhóm HP). */
export const agentApi = {
  mine: () => api<T.AgentConnectionPage>("/api/agent-connections"),
  revoke: (grantId: string) => api<T.CountResult>(`/api/agent-connections/${grantId}`, { method: "DELETE" }),
  revokeAll: () => api<T.CountResult>("/api/agent-connections/revoke-all", { method: "POST" }),
};

/** Trợ lý AI trò chuyện (giảng viên và sinh viên). */
export const chatApi = {
  send: (messages: { role: "user" | "assistant"; content: string }[]) =>
    api<{ reply: string }>("/api/ai/chat", { body: { messages } }),
};

export type ImportRow = { row?: number; code: string; name: string; email: string; unit?: string; major?: string };

/** Admin (mục 6.1 – 6.6). */
export const adminApi = {
  search: (params: { q?: string; role?: string; active?: boolean; page?: number; size?: number }) =>
    api<T.Page<T.Account>>(`/api/admin/accounts${q(params)}`),
  get: (id: string) => api<T.Account>(`/api/admin/accounts/${id}`),
  role: (id: string, role: T.Role) => api<T.Account>(`/api/admin/accounts/${id}/role`, { method: "PUT", body: { role } }),
  reset: (id: string) =>
    api<{ email: string; emailed: boolean; temporaryPassword?: string }>(`/api/admin/accounts/${id}/reset-password`, { method: "POST" }),
  deactivate: (id: string) => api<T.Account>(`/api/admin/accounts/${id}/deactivate`, { method: "POST" }),
  activate: (id: string) => api<T.Account>(`/api/admin/accounts/${id}/activate`, { method: "POST" }),
  remove: (id: string, confirmCode: string) => api(`/api/admin/accounts/${id}/delete`, { body: { confirmCode } }),
  checkImport: (role: T.Role, rows: ImportRow[]) =>
    api<{ total: number; valid: number; issues: T.RowIssue[] }>("/api/admin/accounts/import/check", { body: { role, rows } }),
  importAccounts: (role: T.Role, rows: ImportRow[]) =>
    api<{ imported: number; totalAccounts: number; message: string }>("/api/admin/accounts/import", { body: { role, rows } }),
};

/** Hỗ trợ học tập (Figma "06 · AI"): nhắc hạn, trợ lý theo học liệu, luyện tập, chấm nháp, phân tích. */
export const reminderApi = {
  due: () => api<T.DueReminder[]>("/api/admin/reminders/due"),
  send: () => api<T.ReminderScan>("/api/admin/reminders/send", { method: "POST" }),
  log: () => api<T.ReminderEntry[]>("/api/admin/reminders/log"),
};

export const studyAssistApi = {
  ask: (lessonId: string, question: string) => api<T.TutorAnswer>(`/api/student/assist/lessons/${lessonId}/ask`, { body: { question } }),
  practice: (lessonId: string, fromPage: number, toPage: number, count = 3) =>
    api<T.PracticeSet>(`/api/student/assist/lessons/${lessonId}/practice`, { body: { fromPage, toPage, count } }),
};

export const teachingAssistApi = {
  drafts: (courseId: string) => api<T.EssayDraft[]>(`/api/lecturer/assist/courses/${courseId}/essay-drafts`),
  approve: (attemptId: string, questionId: string, points: number, comment: string) =>
    api<T.EssayDraft>(`/api/lecturer/assist/attempts/${attemptId}/questions/${questionId}/approve`, { body: { points, comment } }),
  insights: (courseId: string) => api<T.CourseInsights>(`/api/lecturer/assist/courses/${courseId}/insights`),
};
