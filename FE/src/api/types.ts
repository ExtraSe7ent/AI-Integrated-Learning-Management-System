/** Types mirroring the backend wrappers (vn.edu.vju.lms.wrapper). Fields that are null on the server are omitted. */

export type Role = "sinh-vien" | "giang-vien" | "truong-nhom-hp" | "truong-khoa" | "admin";

export type Account = {
  id: string;
  name: string;
  email: string;
  role: Role;
  roleLabel: string;
  unit?: string;
  major?: string;
  active: boolean;
  mustChange: boolean;
  createdAt?: string;
  lastLoginAt?: string;
};

export type Page<T> = { content: T[]; page: number; size: number; totalElements: number; totalPages: number };

export type RowIssue = { row: number; code: string; message: string };

export type CourseCard = {
  id: string;
  code: string;
  name: string;
  credits?: number;
  semester: string;
  status: string;
  lecturerId?: string;
  lecturerName?: string;
  leaderId?: string;
  leaderName?: string;
  studentCount: number;
  lessonCount: number;
  progress?: number;
  recentlyCreated: boolean;
  openFeedback?: number;
  newResponses?: number;
  reviewedLessons?: number;
  continueLessonId?: string;
  continueLabel?: string;
  completion?: number;
};

export type PersonOption = {
  id: string;
  name: string;
  email: string;
  unit?: string;
  cohort?: string;
  teachingCount: number;
  enrolled: boolean;
};

export type EnrolledStudent = { id: string; name: string; email: string; addedAt: string };
export type CourseDetail = { course: CourseCard; students: EnrolledStudent[] };
export type EnrollCheck = { total: number; valid: number; issues: RowIssue[]; validCodes: string[] };
export type CountResult = { count: number; message: string };

export type LessonItem = {
  id: string;
  title: string;
  position: number;
  status: "DRAFT" | "PUBLISHED";
  hasSlide: boolean;
  slidePages?: number;
  slideFileName?: string;
  publishedAt?: string;
  updatedAt?: string;
  questionCount: number;
  referenceCount: number;
  openFeedback: number;
  pendingChanges: number;
};

export type SlideInfo = { fileName: string; pages?: number; size?: number; url: string; pending: boolean; minutes: number };

export type VideoSource = "YOUTUBE" | "VIMEO" | "UPLOAD";

/** Video trong tài liệu tham khảo (mục 2.10, 3.11). streamUrl: địa chỉ có chữ ký để phát video tải lên. */
export type VideoInfo = {
  source: VideoSource;
  videoId?: string;
  watchUrl?: string;
  thumbnailUrl?: string;
  durationSeconds?: number;
  status: "READY" | "PROCESSING" | "FAILED";
  statusMessage?: string;
  description?: string;
  addedBy?: string;
  streamUrl?: string;
};

export type WatchInfo = { positionSeconds: number; percent: number; completed: boolean };

export type VideoLookup = {
  source: "YOUTUBE" | "VIMEO";
  videoId: string;
  watchUrl: string;
  title: string;
  thumbnailUrl?: string;
  durationSeconds?: number;
  description?: string;
  warning?: string;
};

export type ReferenceView = {
  id: string;
  kind: "FILE" | "LINK" | "VIDEO";
  title: string;
  url?: string;
  fileName?: string;
  fileSize?: number;
  mime?: string;
  createdAt: string;
  openedCount?: number;
  totalStudents?: number;
  pendingAction?: "CREATE" | "DELETE";
  opened?: boolean;
  video?: VideoInfo;
  watch?: WatchInfo;
};

export type PhaseSettings = { phase: "PRE" | "POST"; openAt?: string; closeAt?: string; title?: string; durationMinutes?: number };

export type LessonDetail = {
  lesson: LessonItem;
  courseId: string;
  courseCode: string;
  courseName: string;
  lecturerName: string;
  slide?: SlideInfo;
  pendingSlide?: SlideInfo;
  references: ReferenceView[];
  pre: PhaseSettings;
  post: PhaseSettings;
  studentCount: number;
};

export type LessonStudentRow = {
  id: string;
  name: string;
  slidePage: number;
  slidePages: number;
  preAnswered: number;
  preTotal: number;
  preDone: boolean;
  lastAccessAt?: string;
};

export type PendingChange = { kind: string; action: string; label: string; detail: string };
export type PendingChanges = { changes: PendingChange[]; affectedStudents: number; attemptsToRegrade: number; openFeedback: number };

export type QuestionType = "MCQ" | "FILL" | "ESSAY";
export type QuestionView = {
  id?: string;
  phase: "PRE" | "POST";
  number: number;
  type: QuestionType;
  content: string;
  options?: string[];
  correctIndex?: number;
  blanks?: string[][];
  sampleAnswer?: string;
  explanation?: string;
  points: number;
  pendingAction?: "CREATE" | "UPDATE" | "DELETE";
  aiSuggested: boolean;
};
export type QuestionGroups = { preSettings: PhaseSettings; pre: QuestionView[]; postSettings: PhaseSettings; post: QuestionView[] };
export type QuestionRequest = {
  phase: "PRE" | "POST";
  type: QuestionType;
  content: string;
  options?: string[];
  correctIndex?: number;
  blanks?: string[][];
  sampleAnswer?: string;
  explanation?: string;
  points: number;
};

export type ContinueCard = { courseId: string; courseCode: string; courseName: string; lessonId: string; lessonTitle: string; progress: number };
export type TaskItem = {
  lessonId: string;
  courseId: string;
  courseCode: string;
  courseName: string;
  title: string;
  phase: "PRE" | "POST";
  dueAt?: string;
  urgency: "URGENT" | "SOON" | "NORMAL";
};
export type AppealItem = { id: string; courseId: string; question: string; courseName: string; createdAt: string; status: "PENDING" | "REVIEWED" };
export type StudentOverview = { continueLearning?: ContinueCard; tasks: TaskItem[]; appeals: AppealItem[] };
export type Activity = { key: "SLIDE" | "VIDEO" | "REFERENCES" | "PRE" | "POST"; title: string; subtitle: string; done: boolean; locked: boolean };
export type OutlineLesson = { id: string; title: string; position: number; doneCount: number; totalCount: number; activities: Activity[] };
export type CourseOutline = { course: CourseCard; progress: number; lessons: OutlineLesson[] };
export type SlidePageDesc = { page: number; title?: string; content?: string; example?: string };
export type VideoChapterDesc = { referenceId: string; startSeconds: number; title?: string; content?: string };
export type VideoPartInput = { startSeconds: number; title?: string; content?: string; example?: string };
export type VideoDescription = {
  summary?: string;
  durationSeconds?: number;
  chapters: (VideoPartInput & { id?: string })[];
};

export type StudentLesson = {
  id: string;
  courseId: string;
  courseCode: string;
  courseName: string;
  title: string;
  courseProgress: number;
  slide?: SlideInfo;
  slidePage: number;
  slideDone: boolean;
  references: ReferenceView[];
  videos: ReferenceView[];
  preview: boolean;
  slideDescription?: string;
  slidePages?: SlidePageDesc[];
  videoChapters?: VideoChapterDesc[];
};
export type ProgressResult = { slideDone: boolean; justCompleted: boolean; courseProgress: number };

export type StudentQuestion = { id: string; number: number; type: QuestionType; content: string; options?: string[]; blankCount: number; points: number };
export type Answers = Record<string, string[]>;
export type PreClassView = {
  lessonId: string;
  title: string;
  openAt?: string;
  dueAt?: string;
  open: boolean;
  lockReason?: string;
  submitted: boolean;
  submittedAt?: string;
  questions: StudentQuestion[];
  answers: Answers;
  score?: number;
  maxScore?: number;
};
export type AttemptSummary = {
  id: string;
  number: number;
  official: boolean;
  startedAt: string;
  submittedAt?: string;
  score?: number;
  maxScore?: number;
  previousScore?: number;
  appealStatus?: "PENDING" | "RESPONDED";
  appealId?: string;
};
export type PostClassView = {
  lessonId: string;
  lessonTitle: string;
  title: string;
  durationMinutes: number;
  questionCount: number;
  totalPoints: number;
  openAt?: string;
  closeAt?: string;
  open: boolean;
  closed: boolean;
  lockReason?: string;
  inProgress?: AttemptSummary;
  attempts: AttemptSummary[];
};
export type QuestionReview = {
  questionId: string;
  number: number;
  type: QuestionType;
  content: string;
  options?: string[];
  yourAnswer: string[];
  correctAnswer: string[];
  points: number;
  max: number;
  status: "CORRECT" | "PARTIAL" | "WRONG";
  explanation?: string;
  aiComment?: string;
};
export type AttemptView = {
  id: string;
  lessonId: string;
  phase: "PRE" | "POST";
  number: number;
  official: boolean;
  startedAt: string;
  deadlineAt?: string;
  submittedAt?: string;
  questions: StudentQuestion[];
  answers: Answers;
  score?: number;
  maxScore?: number;
  review?: QuestionReview[];
};
export type AppealView = {
  id: string;
  attemptId: string;
  attemptNumber: number;
  lessonId: string;
  lessonTitle: string;
  courseId: string;
  courseCode: string;
  courseName: string;
  studentId: string;
  studentName: string;
  questionId: string;
  questionNumber: number;
  questionType?: QuestionType;
  questionContent?: string;
  questionOptions?: string[];
  studentAnswer: string[];
  correctAnswer: string[];
  reason: string;
  status: "PENDING" | "RESPONDED";
  oldPoints?: number;
  newPoints?: number;
  maxPoints?: number;
  oldTotal?: number;
  newTotal?: number;
  response?: string;
  createdAt: string;
  respondedAt?: string;
  respondedByName?: string;
  aiComment?: string;
  aiPoints?: number;
};
export type CourseOption = { id: string; code: string; name: string };
export type ResultsView = {
  courses: CourseOption[];
  courseId?: string;
  courseCode?: string;
  courseName?: string;
  liveSessions: number;
  averageScore?: number;
  selfStudyScore?: number;
  assignments: { lessonId: string; title: string; score?: number; status: string }[];
  selfStudy: { lessonId: string; title: string; status: string }[];
  trend: { lessonId: string; label: string; score?: number; average?: number }[];
};

export type LiveType = "MCQ" | "MULTI" | "FILL";
export type LiveSessionRow = {
  id: string;
  code: string;
  title: string;
  lessonId: string;
  lessonTitle: string;
  courseId: string;
  courseCode: string;
  courseName: string;
  date: string;
  status: "WAITING" | "RUNNING" | "ENDED";
  joined: number;
  enrolled: number;
};
export type LiveQuestionView = {
  id?: string;
  number: number;
  type: LiveType;
  content: string;
  options?: string[];
  correct: string[];
  explanation?: string;
  seconds: number;
};
export type LiveState = {
  status: string;
  phase: "WAITING" | "COUNTDOWN" | "QUESTION" | "REVEAL" | "FINISHED" | "ENDED";
  index: number;
  total: number;
  remainingMs: number;
  countdown: number;
};
export type RankRow = { rank: number; studentId: string; name: string; score: number; correct: number };
export type QuestionStats = { questionId: string; optionCounts: number[]; answered: number; participants: number; correctCount: number };
export type LiveHostView = {
  session: LiveSessionRow;
  participants: string[];
  questions: LiveQuestionView[];
  state: LiveState;
  current?: QuestionStats;
  leaderboard: RankRow[];
  totalSeconds: number;
};
export type LiveReviewItem = {
  number: number;
  type: LiveType;
  content: string;
  options?: string[];
  correct: string[];
  yourAnswer: string[];
  correctAnswer: boolean;
  explanation?: string;
};
export type MyLiveResult = {
  rank: number;
  participants: number;
  score: number;
  correct: number;
  total: number;
  averageSeconds: number;
  leaderboard: RankRow[];
  review: LiveReviewItem[];
};
export type StudentLiveView = {
  sessionId: string;
  title: string;
  courseCode: string;
  courseName: string;
  lessonTitle: string;
  state: LiveState;
  question?: { id: string; number: number; type: LiveType; content: string; options?: string[]; seconds: number };
  myAnswer?: string[];
  lastCorrect?: boolean;
  correct?: string[];
  explanation?: string;
  result?: MyLiveResult;
};
export type LiveResultView = {
  session: LiveSessionRow;
  participants: number;
  enrolled: number;
  correctRate: number;
  durationSeconds: number;
  questionCount: number;
  ranking: RankRow[];
  questions: {
    number: number;
    type: LiveType;
    content: string;
    options?: string[];
    correct: string[];
    correctRate: number;
    distribution: number[];
    averageSeconds: number;
    mostWrong: boolean;
  }[];
};

export type ScheduleRow = {
  courseId: string;
  courseCode: string;
  courseName: string;
  startAt: string;
  endAt?: string;
  room?: string;
  kind?: string;
  topic?: string;
  studentCount: number;
};
export type LecturerOverview = {
  upcoming?: ScheduleRow;
  today: ScheduleRow[];
  pendingAppeals: number;
  openFeedback: number;
  feedbackByCourse: { courseId: string; courseCode: string; count: number }[];
};
export type Metric = { percent: number; done: number; total: number; label: string };
export type TrackingView = {
  courseId: string;
  courseCode: string;
  courseName: string;
  preparation: Metric;
  live: Metric;
  postClass: Metric;
  attention: { studentId: string; name: string; reason: string; progress: number }[];
  preparationByLesson: { lessonId: string; title: string; date?: string; slideDone: number; preDone: number; hasPre: boolean; total: number }[];
  sessions: { id: string; code: string; date: string; joined: number; total: number; accuracy?: number; status: string }[];
  assignments: {
    lessonId: string;
    title: string;
    lessonTitle: string;
    due?: string;
    submitted: number;
    total: number;
    average?: number;
    max?: number;
    open: boolean;
  }[];
};
export type GradebookView = {
  courseId: string;
  courseCode: string;
  courseName: string;
  columns: { lessonId: string; title: string }[];
  rows: {
    studentId: string;
    name: string;
    email?: string;
    selfStudy?: number;
    averageScore?: number;
    liveCorrectRate?: number;
    lastAccess?: string;
    scores: (number | null)[];
  }[];
};
export type StudentDetail = { student: Account; results: ResultsView };

export type FeedbackStatus = "OPEN" | "KEPT" | "FIXED" | "CLOSED";
export type FeedbackMessage = { id: string; authorId: string; authorName: string; authorRole?: string; kind: string; content: string; createdAt: string };
export type FeedbackView = {
  id: string;
  courseId: string;
  courseCode: string;
  courseName: string;
  lessonId: string;
  lessonTitle: string;
  targetType: "SLIDE" | "QUESTION" | "REFERENCE";
  targetId?: string;
  targetLabel: string;
  leaderId: string;
  leaderName: string;
  lecturerId: string;
  lecturerName: string;
  content: string;
  status: FeedbackStatus;
  flag?: "REOPENED" | "REMINDED";
  revisedFileName?: string;
  leaderUnread: boolean;
  seenByLecturerAt?: string;
  lastRemindedAt?: string;
  canRemind: boolean;
  createdAt: string;
  updatedAt: string;
  messages: FeedbackMessage[];
};
export type FeedbackBox = { todo: number; waiting: number; closed: number; items: FeedbackView[] };

export type LeaderOverview = {
  lecturerResponded: number;
  unseen: number;
  unseenSince?: string;
  needReReview: number;
  firstReReviewLessonId?: string;
  firstUnseenId?: string;
  firstRespondedId?: string;
  courses: CourseCard[];
  stats: { open: number; waitingLecturer: number; lecturerResponded: number; closed: number };
};
export type DeanOverview = {
  semester: string;
  semesters: string[];
  courses: number;
  students: number;
  completion: number;
  tasks: { courseId: string; kind: string; title: string; detail: string }[];
  rows: CourseCard[];
};
export type AgentGrant = { id: string; userId: string; clientId: string; clientName: string; scopes: string[]; createdAt: number; expiresAt: number };
export type AgentConnectionPage = { status: "READY" | "DISABLED"; mcpUrl?: string; manageUrl?: string; connections: AgentGrant[] };
export type NotificationView = { id: string; category: string; message: string; link?: string; read: boolean; createdAt: string };
export type NotificationList = { unread: number; items: NotificationView[] };

/* Hỗ trợ học tập (Figma "06 · AI"). */
export type DueReminder = {
  studentId: string;
  studentName: string;
  studentEmail?: string;
  courseId: string;
  courseCode: string;
  lessonId: string;
  title: string;
  phase: "PRE" | "POST";
  deadline: string;
  progress: string;
  reminded: boolean;
  emailSubject: string;
  emailBody: string;
};
export type ReminderEntry = {
  id: string;
  createdAt: string;
  studentId: string;
  studentName: string;
  courseCode: string;
  lessonTitle: string;
  channel: "SYSTEM" | "EMAIL";
  status: "RECORDED" | "SENT" | "SIMULATED";
};
export type ReminderScan = { students: number; recorded: number; emailed: number; mailConfigured: boolean; due: DueReminder[] };
export type TutorAnswer = { answer: string; pages: number[]; grounded: boolean; simulated: boolean };
export type PracticeQuestion = { number: number; content: string; options: string[]; correctIndex: number; explanation: string };
export type PracticeSet = { lessonTitle: string; fromPage: number; toPage: number; questions: PracticeQuestion[] };
export type EssayDraft = {
  attemptId: string;
  questionId: string;
  studentId: string;
  studentName: string;
  lessonId: string;
  lessonTitle: string;
  question: string;
  answer: string;
  aiPoints: number;
  aiComment?: string;
  max: number;
  submittedAt: string;
};
export type InsightRow = { topic: string; observed: string; suggestion: string; lessonId: string; wrong: number; total: number };
export type CourseInsights = {
  courseId: string;
  courseCode: string;
  courseName: string;
  rows: InsightRow[];
  studentsNeedingSupport: number;
  attempts: number;
};
