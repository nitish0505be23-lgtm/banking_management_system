import { useEffect, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import {
  Activity,
  ArrowDownLeft,
  ArrowRight,
  ArrowUpRight,
  BarChart3,
  Check,
  ChevronDown,
  CircleDollarSign,
  Clock3,
  Code2,
  Database,
  Eye,
  EyeOff,
  GitBranch,
  Layers3,
  LockKeyhole,
  Menu,
  Network,
  Server,
  ShieldCheck,
  Sparkles,
  Workflow,
  X,
  Zap,
} from "lucide-react";
import { getCurrentUser, signIn, signOut, signUp } from "./authApi.js";
import AccountDashboard from "./AccountDashboard.jsx";
import ThemeToggle from "./ThemeToggle.jsx";
import { useTheme } from "./useTheme.js";

const reveal = {
  hidden: { opacity: 0, y: 22 },
  visible: { opacity: 1, y: 0, transition: { duration: 0.55, ease: "easeOut" } },
};

const featureCards = [

];

const technologyGroups = [


];

const architectureSteps = [
  "Client request",
  "Spring Boot REST API",
  "Transaction processing engine",
  "Multithreaded execution",
  "Concurrency control",
  "PostgreSQL database",
  "Transaction result",
];

function Brand({ light = false }) {
  return (
    <a
      href="#home"
      className={`inline-flex items-center gap-2.5 font-display text-[15px] font-extrabold tracking-[0.12em] ${
        light ? "text-white" : "text-ink"
      }`}
      aria-label="BankFlow home"
    >
      <span>BANKFLOW</span>
    </a>
  );
}

function Button({ children, href, onClick, variant = "primary", className = "" }) {
  const styles =
    variant === "primary"
      ? "bg-blue-600 text-white shadow-[0_8px_24px_rgba(36,99,235,0.2)] hover:bg-blue-700"
      : variant === "dark"
        ? "bg-ink text-white hover:bg-slate-800"
        : "border border-slate-200 bg-white text-ink hover:border-blue-200 hover:text-blue-700";

  const Element = href ? "a" : "button";
  return <Element className={`button ${styles} ${className}`} href={href} onClick={onClick} type={href ? undefined : "button"}>{children}</Element>;
}

function Navbar({ onOpenAuth, user, onSignOut, theme, onToggleTheme }) {
  const [menuOpen, setMenuOpen] = useState(false);
  const links = user
    ? []
    : [
        ["Features", "#features"],
        ["Technology", "#technology"],
        ["Performance", "#performance"],
        ["About", "#about"],
      ];
  const mobileLinks = [
    ["Home", "#home"],
    ...(user ? [["My account", "#account-overview"]] : []),
    ...(user?.role === "ADMIN" ? [["Admin console", "/admin"]] : []),
    ...links,
  ];

  return (
    <header className="site-header fixed inset-x-0 top-0 z-50 border-b border-slate-200/70 bg-white/85 backdrop-blur-xl">
      <nav className="page-shell flex h-[76px] items-center justify-between" aria-label="Main navigation">
        <Brand />
        <div className="hidden items-center gap-8 md:flex">
          <a className="nav-link" href="#home">Home</a>
          {user && <a className="nav-link" href="#account-overview">My account</a>}
          {user?.role === "ADMIN" && <a className="nav-link" href="/admin">Admin console</a>}
          {links.map(([label, href]) => (
            <a className="nav-link" href={href} key={label}>{label}</a>
          ))}
        </div>
        <div className="hidden items-center gap-3 md:flex">
          <ThemeToggle onToggle={onToggleTheme} theme={theme} />
          {user ? (
            <>
              <span className="text-sm font-semibold text-slate-600">Hi, {user.fullName}</span>
              <Button onClick={onSignOut} variant="outline" className="!px-4 !py-2.5">Sign out</Button>
            </>
          ) : (
            <>
              <Button onClick={() => onOpenAuth("login")} variant="outline" className="!px-4 !py-2.5">Login</Button>
              <Button onClick={() => onOpenAuth("signup")} className="!px-4 !py-2.5">Get started <ArrowRight size={15} /></Button>
            </>
          )}
        </div>
        <button
          className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-slate-200 text-ink md:hidden"
          type="button"
          aria-label={menuOpen ? "Close menu" : "Open menu"}
          aria-expanded={menuOpen}
          onClick={() => setMenuOpen(!menuOpen)}
        >
          {menuOpen ? <X size={20} /> : <Menu size={20} />}
        </button>
      </nav>
      {menuOpen && (
        <div className="site-mobile-menu border-t border-slate-100 bg-white px-6 pb-5 pt-3 md:hidden">
          <div className="mx-auto flex max-w-7xl flex-col gap-1">
            {mobileLinks.map(([label, href]) => (
              <a className="rounded-lg px-3 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50" href={href} key={label} onClick={() => setMenuOpen(false)}>
                {label}
              </a>
            ))}
            <div className="mt-2 flex gap-2">
              <ThemeToggle onToggle={onToggleTheme} theme={theme} />
              {user ? (
                <Button onClick={() => { setMenuOpen(false); onSignOut(); }} variant="outline" className="flex-1">Sign out</Button>
              ) : (
                <>
                  <Button onClick={() => { setMenuOpen(false); onOpenAuth("login"); }} variant="outline" className="flex-1">Login</Button>
                  <Button onClick={() => { setMenuOpen(false); onOpenAuth("signup"); }} className="flex-1">Get started <ArrowRight size={15} /></Button>
                </>
              )}
            </div>
          </div>
        </div>
      )}
    </header>
  );
}

function AuthDialog({ mode, onClose, onModeChange, user, onAuthenticated }) {
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const fullNameInput = useRef(null);
  const emailInput = useRef(null);
  const isSignup = mode === "signup";
  const reduceMotion = useReducedMotion();
  const modalTransition = reduceMotion
    ? { duration: 0 }
    : { duration: 0.24, ease: [0.22, 0.61, 0.36, 1] };

  useEffect(() => {
    if (user) return;
    (isSignup ? fullNameInput.current : emailInput.current)?.focus();
  }, [isSignup, user]);

  function changeMode(nextMode) {
    if (submitting || nextMode === mode) return;
    setError("");
    setPasswordVisible(false);
    onModeChange(nextMode);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setSubmitting(true);
    try {
      const authenticatedUser = isSignup
        ? await signUp({ fullName, email, password })
        : await signIn({ email, password });
      onAuthenticated(authenticatedUser);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "The request could not be completed.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <motion.div
      animate={{ opacity: 1 }}
      className="fixed inset-0 z-[60] flex items-center justify-center overflow-y-auto bg-slate-950/55 p-4 backdrop-blur-sm"
      exit={{ opacity: 0 }}
      initial={{ opacity: 0 }}
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
      transition={{ duration: reduceMotion ? 0 : 0.18 }}
    >
      <motion.section
        animate={{ opacity: 1, scale: 1, y: 0 }}
        aria-labelledby="auth-title"
        aria-modal="true"
        className="auth-dialog-card relative my-auto grid w-full max-w-[880px] overflow-hidden rounded-[26px] bg-white shadow-2xl md:grid-cols-[0.88fr_1.12fr]"
        exit={{ opacity: 0, scale: reduceMotion ? 1 : 0.97, y: reduceMotion ? 0 : 12 }}
        initial={{ opacity: 0, scale: reduceMotion ? 1 : 0.95, y: reduceMotion ? 0 : 18 }}
        role="dialog"
        transition={modalTransition}
      >
        <aside className="auth-dialog-aside hidden flex-col justify-between p-8 text-white md:flex lg:p-10">
          <div className="auth-dialog-orbit auth-dialog-orbit-one" />
          <div className="auth-dialog-orbit auth-dialog-orbit-two" />
          <Brand light />
          <div className="auth-dialog-aside-main">
            <span className="auth-dialog-shield"><ShieldCheck size={22} /></span>
            <p className="mt-7 text-[10px] font-bold uppercase tracking-[0.2em] text-blue-200">BankFlow digital banking</p>
            <h2 className="mt-3 font-display text-3xl font-extrabold leading-tight tracking-tight">
              Banking that keeps you in control.
            </h2>
            <p className="mt-4 max-w-xs text-sm leading-6 text-blue-100/75">
              A clearer view of your accounts, transfers, and everyday activity starts here.
            </p>
          </div>
          <div className="space-y-3 text-xs font-medium text-blue-100/85">
            <p className="flex items-center gap-2"><Check size={14} /> Keep your account activity together</p>
            <p className="flex items-center gap-2"><Check size={14} /> Stay on top of every transfer</p>
          </div>
        </aside>

        <div className="auth-dialog-form-pane relative p-6 sm:p-9">
          <button
            aria-label="Close dialog"
            className="absolute right-4 top-4 z-10 grid h-9 w-9 place-items-center rounded-full text-slate-500 transition hover:bg-slate-100 sm:right-6 sm:top-6"
            onClick={onClose}
            type="button"
          >
            <X size={18} />
          </button>
          {user ? (
            <div className="flex min-h-[420px] flex-col items-center justify-center py-8 text-center">
              <span className="auth-success-mark"><Check size={26} /></span>
              <h2 className="mt-5 font-display text-2xl font-bold text-ink" id="auth-title">You’re signed in</h2>
              <p className="mt-2 max-w-xs text-sm leading-6 text-slate-500">Welcome, {user.fullName}. Your session is securely connected.</p>
              <button className="button mt-7 bg-blue-600 text-white hover:bg-blue-700" onClick={onClose} type="button">Continue <ArrowRight size={15} /></button>
            </div>
          ) : (
            <>
              <motion.div
                animate={{ opacity: 1, y: 0 }}
                initial={{ opacity: 0, y: reduceMotion ? 0 : 8 }}
                key={isSignup ? "signup" : "login"}
                transition={{ duration: reduceMotion ? 0 : 0.2 }}
              >
                <p className="text-[10px] font-bold uppercase tracking-[0.18em] text-blue-600">Your BankFlow account</p>
                <h2 className="mt-2 pr-8 font-display text-[27px] font-extrabold tracking-tight text-ink sm:text-[30px]" id="auth-title">
                  {isSignup ? "Create your account" : "Welcome back"}
                </h2>
                <p className="mt-2 text-sm leading-6 text-slate-500">
                  {isSignup ? "A few details and you’ll be ready to get started." : "Sign in to pick up right where you left off."}
                </p>
              </motion.div>

              <div aria-label="Choose sign-in or account creation" className="auth-mode-switch mt-6" role="group">
                <span
                  aria-hidden="true"
                  className={`auth-mode-highlight ${isSignup ? "auth-mode-highlight-right" : ""}`}
                />
                <button
                  aria-pressed={!isSignup}
                  className={`auth-mode-option ${!isSignup ? "auth-mode-option-active" : ""}`}
                  disabled={submitting}
                  onClick={() => changeMode("login")}
                  type="button"
                >
                  Sign in
                </button>
                <button
                  aria-pressed={isSignup}
                  className={`auth-mode-option ${isSignup ? "auth-mode-option-active" : ""}`}
                  disabled={submitting}
                  onClick={() => changeMode("signup")}
                  type="button"
                >
                  Create account
                </button>
              </div>

              <motion.div
                animate={{ opacity: 1, x: 0 }}
                initial={{ opacity: 0, x: reduceMotion ? 0 : (isSignup ? 18 : -18) }}
                key={`auth-fields-${isSignup ? "signup" : "login"}`}
                transition={{ duration: reduceMotion ? 0 : 0.24, ease: [0.22, 0.61, 0.36, 1] }}
              >
                <form className="mt-6 space-y-4" onSubmit={handleSubmit}>
                  {isSignup && (
                    <motion.label
                      animate={{ height: "auto", opacity: 1 }}
                      className="block overflow-hidden text-sm font-semibold text-slate-700"
                      initial={{ height: 0, opacity: 0 }}
                      transition={{ duration: reduceMotion ? 0 : 0.2 }}
                    >
                      Full name
                      <input
                        autoComplete="name"
                        className="auth-input mt-2"
                        maxLength={120}
                        onChange={(event) => setFullName(event.target.value)}
                        ref={fullNameInput}
                        required
                        value={fullName}
                      />
                    </motion.label>
                  )}
                  <label className="block text-sm font-semibold text-slate-700">
                    Email address
                    <input
                      autoComplete="email"
                      className="auth-input mt-2"
                      maxLength={254}
                      onChange={(event) => setEmail(event.target.value)}
                      ref={emailInput}
                      required
                      type="email"
                      value={email}
                    />
                  </label>
                  <label className="block text-sm font-semibold text-slate-700">
                    Password
                    <span className="auth-password-field mt-2">
                      <input
                        autoComplete={isSignup ? "new-password" : "current-password"}
                        className="auth-input auth-password-input"
                        maxLength={72}
                        minLength={isSignup ? 8 : undefined}
                        onChange={(event) => setPassword(event.target.value)}
                        required
                        type={passwordVisible ? "text" : "password"}
                        value={password}
                      />
                      <button
                        aria-label={passwordVisible ? "Hide password" : "Show password"}
                        aria-pressed={passwordVisible}
                        className="auth-password-toggle"
                        onClick={() => setPasswordVisible((visible) => !visible)}
                        type="button"
                      >
                        {passwordVisible ? <EyeOff size={17} /> : <Eye size={17} />}
                      </button>
                    </span>
                    {isSignup && <span className="mt-1.5 block text-xs font-normal text-slate-400">Use at least 8 characters.</span>}
                  </label>
                  {error && <p className="rounded-xl bg-red-50 px-3.5 py-3 text-sm text-red-700" role="alert">{error}</p>}
                  <button
                    className="auth-submit button w-full bg-blue-600 py-3.5 text-sm text-white shadow-[0_8px_24px_rgba(36,99,235,0.2)] hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
                    disabled={submitting}
                    type="submit"
                  >
                    {submitting ? "Please wait..." : isSignup ? "Create account" : "Sign in"}
                    {!submitting && <ArrowRight size={16} />}
                  </button>
                </form>
                <p className="auth-dialog-note mt-5 flex items-center justify-center gap-2 text-center text-[11px] text-slate-400">
                  <LockKeyhole aria-hidden="true" size={13} />
                  Your account details stay protected by BankFlow.
                </p>
              </motion.div>
            </>
          )}
        </div>
      </motion.section>
    </motion.div>
  );
}

function TransactionRow({ icon: Icon, label, detail, amount, positive, tone }) {
  return (
    <div className="flex items-center justify-between gap-3 py-3.5">
      <div className="flex min-w-0 items-center gap-3">
        <span className={`transaction-icon ${tone}`}><Icon size={16} strokeWidth={2} /></span>
        <span className="min-w-0">
          <span className="block truncate text-[13px] font-semibold text-slate-800">{label}</span>
          <span className="mt-0.5 block text-[11px] text-slate-400">{detail}</span>
        </span>
      </div>
      <span className={`whitespace-nowrap text-[13px] font-semibold ${positive ? "text-emerald-600" : "text-slate-800"}`}>
        {positive ? "+" : "−"}${amount}
      </span>
    </div>
  );
}

function DashboardPreview({ sessionLoading, onOpenAuth }) {
  if (sessionLoading) {
    return (
      <div aria-live="polite" className="rounded-[24px] border border-slate-200 bg-white p-7 shadow-xl">
        <p className="text-sm font-semibold text-slate-600">Checking your sign-in…</p>
        <div className="mt-5 h-10 animate-pulse rounded-lg bg-slate-100" />
        <div className="mt-4 h-20 animate-pulse rounded-lg bg-slate-100" />
      </div>
    );
  }

  return (
    <div className="rounded-[24px] border border-slate-200 bg-white p-7 shadow-xl sm:p-8">
      <p className="text-[11px] font-bold uppercase tracking-[0.18em] text-blue-600">Your account</p>
      <h2 className="mt-3 font-display text-2xl font-extrabold tracking-tight text-ink">Banking, in one place.</h2>
      <p className="mt-3 text-sm leading-6 text-slate-500">
        Sign in to view your accounts, check your balance, and send money within BANKFLOW.
      </p>
      <div className="mt-6 flex flex-wrap gap-3">
        <button className="button bg-blue-600 text-white hover:bg-blue-700" onClick={() => onOpenAuth("login")} type="button">
          Sign in <ArrowRight size={15} />
        </button>
        <button className="button border border-slate-200 bg-white text-ink hover:border-blue-200" onClick={() => onOpenAuth("signup")} type="button">
          Create account
        </button>
      </div>
    </div>
  );
}

  function Hero({ user, sessionLoading, onOpenAuth }) {
    return (
      <section className="hero-grid relative overflow-hidden pb-20 pt-[128px] sm:pb-24 sm:pt-36 lg:pb-28 lg:pt-[166px]" id="home">
        <div className="page-shell relative z-10 grid items-center gap-14 lg:grid-cols-[0.94fr_1.06fr] lg:gap-10">
          <motion.div initial="hidden" animate="visible" variants={reveal} className="max-w-[600px]">
            <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-blue-100 bg-white/80 px-3.5 py-2 text-[11px] font-semibold tracking-wide text-blue-700 shadow-sm">
              <Sparkles size={1} /> TRANSACTION MANAGEMENT SYSTEM...
            </div>
            <h1 className="font-display text-[42px] font-extrabold leading-[1.08] tracking-[-0.055em] text-ink sm:text-[55px] lg:text-[61px]">
              Banking System...
              <span className="mt-1 block bg-gradient-to-r from-blue-600 via-blue-500 to-indigo-500 bg-clip-text text-transparent">
            Build for your Transaction needs    
              </span>
            </h1>
        
            <div className="mt-9 flex flex-wrap items-center gap-x-6 gap-y-3 text-[11px] font-medium text-slate-500">
              <span className="flex items-center gap-2"> Transaction </span>
              <span className="flex items-center gap-2">Handle payments</span>
            </div> 
          </motion.div>
          <DashboardPreview user={user} sessionLoading={sessionLoading} onOpenAuth={onOpenAuth} />
        </div>
      
      </section>
    );
  }

function SectionHeading({ eyebrow, title, description, centered = true }) {
  return (
    <div className={`${centered ? "mx-auto text-center" : ""} max-w-[690px]`}>
      {eyebrow && <p className="mb-3 text-[11px] font-bold uppercase tracking-[0.18em] text-blue-600">{eyebrow}</p>}
      <h2 className="font-display text-[30px] font-extrabold leading-tight tracking-[-0.045em] text-ink sm:text-[40px]">{title}</h2>
      {description && <p className="mt-4 text-[14px] leading-7 text-slate-500 sm:text-[15px]">{description}</p>}
    </div>
  );
}
function Features() {
  return (
    <section className="py-10 bg-white " id="features">
      <div className="page-shell">
        <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {featureCards.map(({ icon: Icon, title, description, tint }) => (
            <article
              className="feature-card group rounded-[20px] border border-slate-200/80 bg-white p-6 transition-all duration-300 hover:-translate-y-1 hover:shadow-lg sm:p-7"
              key={title}
            >
              <span className={`feature-icon ${tint}`}>
                <Icon size={19} strokeWidth={1.9} />
              </span>

              <h3 className="mt-5 font-display text-[16px] font-bold tracking-tight text-ink">
                {title}
              </h3>

              <p className="mt-2.5 text-[13px] leading-6 text-slate-500">
                {description}
              </p>

              <span className="mt-5 inline-flex items-center gap-1 text-[11px] font-semibold text-blue-600 opacity-0 transition-all group-hover:translate-x-1 group-hover:opacity-100">
                Learn more <ArrowRight size={13} />
              </span>
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}

function Performance() {
  return (
    <section
      className="section-pad overflow-hidden bg-[#0b1830] text-white"
      id="performance"
    >
      <div className="page-shell">
        <div className="mx-auto max-w-3xl text-center">
          <p className="mb-3 text-[11px] font-bold uppercase tracking-[0.18em] text-blue-300">
            Built for  workloads
          </p>

          <h2 className="font-display text-[30px] font-extrabold leading-tight tracking-[-0.045em] sm:text-[40px]">
            Engineered for  transaction processing
          </h2>

          <div className="mx-auto mt-8 flex max-w-md items-center gap-4 rounded-2xl border border-white/10 bg-white/[0.045] p-5 text-left">
            <span className="grid h-11 w-11 shrink-0 place-items-center rounded-xl bg-blue-500/15 text-blue-300">
              <ShieldCheck size={22} />
            </span>

            <div>
              <h3 className="text-sm font-bold text-white">
                Reliability First
              </h3>
              <p className="mt-1 text-xs leading-5 text-slate-300/65">
                Accuracy and consistency come before speed.
              </p>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}


function Technology() {
  return (
    <section className="section-pad bg-[#f7f9fc]" id="technology">
      <div className="page-shell">
        <SectionHeading
          eyebrow="Technology"
          title="A stack chosen for reliability."
          description="Familiar, proven technologies underpin each layer—from a secure Java backend to a modern, testable interface."
        />
        <div className="mt-12 grid gap-4 lg:grid-cols-3">
          {technologyGroups.map(({ title, technologies, icon: Icon, color }, index) => (
            <motion.article
              className="rounded-[20px] border border-slate-200/80 bg-white p-6 shadow-[0_4px_20px_rgba(17,38,76,0.025)] sm:p-7"
              key={title}
              initial={{ opacity: 0, y: 18 }}
              whileInView={{ opacity: 1, y: 0 }}
              viewport={{ once: true }}
              transition={{ duration: 0.45, delay: index * 0.08 }}
            >
              <div className="flex items-center gap-3">
                <span className={`tech-icon ${color}`}><Icon size={17} /></span>
                <h3 className="font-display text-[15px] font-bold text-ink">{title}</h3>
              </div>
              <div className="mt-5 flex flex-wrap gap-2">
                {technologies.map((technology) => (
                  <span className="tech-pill" key={technology}>{technology}</span>
                ))}
              </div>
            </motion.article>
          ))}
        </div>
      </div>
    </section>
  );
}

function HowItWorks() {
  return (
    <section className="section-pad bg-white" id="about">
      <div className="page-shell">
        <SectionHeading
          eyebrow="How it works"
          title="A request, handled with care."
          description="Each transaction moves through a deliberate processing path, with concurrency safeguards and a consistent result."
        />
        <div className="relative mt-12">
          <div className="absolute left-[22px] top-8 hidden h-[calc(100%-64px)] w-px bg-gradient-to-b from-blue-300 via-blue-200 to-blue-100 sm:block lg:left-1/2 lg:top-1/2 lg:h-px lg:w-[calc(100%-90px)] lg:-translate-y-1/2 lg:bg-gradient-to-r" />
          <div className="relative grid gap-3 sm:grid-cols-2 lg:grid-cols-7">
            {architectureSteps.map((step, index) => (
              <motion.div
                className="flex items-center gap-3 rounded-[16px] border border-slate-200/80 bg-white p-3.5 shadow-[0_6px_20px_rgba(17,38,76,0.035)] sm:items-start sm:flex-col sm:p-4 lg:items-center lg:border-0 lg:bg-transparent lg:text-center lg:shadow-none"
                key={step}
                initial={{ opacity: 0, y: 12 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true }}
                transition={{ duration: 0.35, delay: index * 0.05 }}
              >
                <span className={`relative z-10 grid h-10 w-10 shrink-0 place-items-center rounded-[13px] text-[12px] font-bold ${index === 6 ? "bg-emerald-50 text-emerald-700 ring-1 ring-emerald-100" : "bg-blue-50 text-blue-700 ring-1 ring-blue-100"}`}>
                  {index === 6 ? <Check size={17} /> : `0${index + 1}`}
                </span>
                <span className="text-[12px] font-semibold leading-5 text-slate-700 sm:mt-1 lg:max-w-[110px]">{step}</span>
                {index < architectureSteps.length - 1 && <ArrowRight className="ml-auto text-slate-300 sm:hidden" size={15} />}
              </motion.div>
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}

function Footer() {
  return (
    <footer className="site-footer relative overflow-hidden bg-[#0b1830] text-white">
      <div aria-hidden="true" className="footer-glow footer-glow-one" />
      <div aria-hidden="true" className="footer-glow footer-glow-two" />
      <div className="page-shell relative z-10 grid gap-10 py-12 sm:grid-cols-[1.4fr_1fr_1fr] sm:py-16">
        <div className="max-w-sm">
          <Brand light />
          <p className="mt-4 text-sm leading-6 text-slate-300/75">
            Thoughtful tools for everyday banking. Explore your account, follow transactions, and stay in control.
          </p>
        </div>
        <div>
          <h2 className="text-xs font-bold uppercase tracking-[0.16em] text-blue-200">Explore</h2>
          <nav aria-label="Footer navigation" className="mt-4 flex flex-col items-start gap-3">
            <a className="site-footer-link" href="#features">Features</a>
            <a className="site-footer-link" href="#technology">Technology</a>
            <a className="site-footer-link" href="#about">How it works</a>
          </nav>
        </div>
        <div>
          <h2 className="text-xs font-bold uppercase tracking-[0.16em] text-blue-200">BankFlow</h2>
          <p className="mt-4 text-sm leading-6 text-slate-300/75">
            A secure, clear view of your banking activity—wherever you are.
          </p>
        </div>
      </div>
      <div className="border-t border-white/10">
        <div className="page-shell flex flex-col gap-3 py-5 text-[11px] text-slate-400 sm:flex-row sm:items-center sm:justify-between">
          <p>© {new Date().getFullYear()} BankFlow. All rights reserved.</p>
          <p className="inline-flex items-center gap-2">
            <ShieldCheck aria-hidden="true" className="text-emerald-300" size={14} />
            Banking made clear, one transaction at a time.
          </p>
        </div>
      </div>
    </footer>
  );
}

export default function App() {
  const { theme, toggleTheme } = useTheme();
  const [authMode, setAuthMode] = useState(null);
  const [user, setUser] = useState(null);
  const [adminSignInRequested, setAdminSignInRequested] = useState(false);
  const [sessionError, setSessionError] = useState("");
  const [sessionLoading, setSessionLoading] = useState(true);
  const location = useLocation();
  const navigate = useNavigate();

  useEffect(() => {
    const params = new URLSearchParams(location.search);
    if (params.get("admin") === "login") {
      setAdminSignInRequested(true);
      setAuthMode("login");
      navigate("/", { replace: true });
    }
  }, [location.search, navigate]);

  useEffect(() => {
    if (adminSignInRequested && user?.role === "ADMIN") {
      setAuthMode(null);
      navigate("/admin", { replace: true });
    }
  }, [adminSignInRequested, navigate, user]);

  useEffect(() => {
    let active = true;
    getCurrentUser()
      .then((currentUser) => {
        if (active) {
          setUser(currentUser);
          setSessionLoading(false);
        }
      })
      .catch((error) => {
        if (active) {
          setSessionError(error.message);
          setSessionLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, []);

  async function handleSignOut() {
    try {
      await signOut();
      setUser(null);
      setSessionError("");
    } catch (error) {
      setSessionError(error instanceof Error ? error.message : "Could not sign out.");
    }
  }

  return (
    <>
      <Navbar
        onOpenAuth={setAuthMode}
        onSignOut={handleSignOut}
        onToggleTheme={toggleTheme}
        theme={theme}
        user={user}
      />
      {sessionError && (
        <div className="fixed right-4 top-[88px] z-40 max-w-sm rounded-xl bg-amber-50 px-4 py-3 text-sm text-amber-800 shadow-lg" role="status">
          {sessionError}
        </div>
      )}
      <main>
        {user ? (
          <AccountDashboard key={user.id} user={user} />
        ) : (
          <>
            <Hero user={user} sessionLoading={sessionLoading} onOpenAuth={setAuthMode} />
            <Features />
            <Performance />
            <Technology />
            <HowItWorks />
          </>
        )}
      </main>
      <Footer />
      <AnimatePresence>
        {authMode && (
          <AuthDialog
            mode={authMode}
            onAuthenticated={(authenticatedUser) => {
              setUser(authenticatedUser);
              setSessionError("");
              if (adminSignInRequested && authenticatedUser.role !== "ADMIN") {
                setSessionError("Signed in successfully, but this account is not authorized for the admin console.");
              }
            }}
            onClose={() => setAuthMode(null)}
            onModeChange={setAuthMode}
            user={user}
          />
        )}
      </AnimatePresence>
    </>
  );
}
