import { useEffect, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { motion } from "framer-motion";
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

function Navbar({ onOpenAuth, user, onSignOut }) {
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
    <header className="fixed inset-x-0 top-0 z-50 border-b border-slate-200/70 bg-white/85 backdrop-blur-xl">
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
        <div className="border-t border-slate-100 bg-white px-6 pb-5 pt-3 md:hidden">
          <div className="mx-auto flex max-w-7xl flex-col gap-1">
            {mobileLinks.map(([label, href]) => (
              <a className="rounded-lg px-3 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50" href={href} key={label} onClick={() => setMenuOpen(false)}>
                {label}
              </a>
            ))}
            <div className="mt-2 flex gap-2">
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
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const isSignup = mode === "signup";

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
    <div className="fixed inset-0 z-[60] flex items-center justify-center overflow-y-auto bg-slate-950/55 p-4 backdrop-blur-sm" onMouseDown={(event) => {
      if (event.target === event.currentTarget) onClose();
    }}>
      <section
        aria-labelledby="auth-title"
        aria-modal="true"
        className="relative my-auto w-full max-w-[440px] rounded-[24px] bg-white p-7 shadow-2xl sm:p-9"
        role="dialog"
      >
        <button
          aria-label="Close dialog"
          className="absolute right-5 top-5 grid h-9 w-9 place-items-center rounded-full text-slate-500 hover:bg-slate-100"
          onClick={onClose}
          type="button"
        >
          <X size={18} />
        </button>
        {user ? (
          <div className="py-8 text-center">
            <span className="mx-auto grid h-14 w-14 place-items-center rounded-full bg-emerald-50 text-emerald-600"><Check size={26} /></span>
            <h2 className="mt-5 font-display text-2xl font-bold text-ink">You’re signed in</h2>
            <p className="mt-2 text-sm text-slate-500">Welcome, {user.fullName}. Your session is securely connected.</p>
            <button className="button mt-7 bg-blue-600 text-white hover:bg-blue-700" onClick={onClose} type="button">Continue</button>
          </div>
        ) : (
          <>
            <p className="text-[11px] font-bold uppercase tracking-[0.18em] text-blue-600">BankFlow account</p>
            <h2 className="mt-2 font-display text-[28px] font-extrabold tracking-tight text-ink" id="auth-title">
              {isSignup ? "Create your account" : "Welcome back"}
            </h2>
            <p className="mt-2 text-sm leading-6 text-slate-500">
              {isSignup ? "Sign up to get started with secure banking." : "Sign in to continue to your account."}
            </p>
            <form className="mt-7 space-y-4" onSubmit={handleSubmit}>
              {isSignup && (
                <label className="block text-sm font-semibold text-slate-700">
                  Full name
                  <input
                    autoComplete="name"
                    className="mt-2 w-full rounded-xl border border-slate-200 px-3.5 py-3 text-sm font-normal outline-none transition focus:border-blue-500 focus:ring-4 focus:ring-blue-100"
                    maxLength={120}
                    onChange={(event) => setFullName(event.target.value)}
                    required
                    value={fullName}
                  />
                </label>
              )}
              <label className="block text-sm font-semibold text-slate-700">
                Email address
                <input
                  autoComplete="email"
                  className="mt-2 w-full rounded-xl border border-slate-200 px-3.5 py-3 text-sm font-normal outline-none transition focus:border-blue-500 focus:ring-4 focus:ring-blue-100"
                  maxLength={254}
                  onChange={(event) => setEmail(event.target.value)}
                  required
                  type="email"
                  value={email}
                />
              </label>
              <label className="block text-sm font-semibold text-slate-700">
                Password
                <input
                  autoComplete={isSignup ? "new-password" : "current-password"}
                  className="mt-2 w-full rounded-xl border border-slate-200 px-3.5 py-3 text-sm font-normal outline-none transition focus:border-blue-500 focus:ring-4 focus:ring-blue-100"
                  maxLength={72}
                  minLength={isSignup ? 8 : undefined}
                  onChange={(event) => setPassword(event.target.value)}
                  required
                  type="password"
                  value={password}
                />
                {isSignup && <span className="mt-1.5 block text-xs font-normal text-slate-400">Use at least 8 characters.</span>}
              </label>
              {error && <p className="rounded-xl bg-red-50 px-3.5 py-3 text-sm text-red-700" role="alert">{error}</p>}
              <button
                className="button w-full bg-blue-600 py-3.5 text-sm text-white shadow-[0_8px_24px_rgba(36,99,235,0.2)] hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
                disabled={submitting}
                type="submit"
              >
                {submitting ? "Please wait..." : isSignup ? "Create account" : "Sign in"}
                {!submitting && <ArrowRight size={16} />}
              </button>
            </form>
            <p className="mt-6 text-center text-sm text-slate-500">
              {isSignup ? "Already have an account?" : "New to BankFlow?"}{" "}
              <button className="font-bold text-blue-600 hover:text-blue-700" onClick={() => onModeChange(isSignup ? "login" : "signup")} type="button">
                {isSignup ? "Sign in" : "Create an account"}
              </button>
            </p>
          </>
        )}
      </section>
    </div>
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
    <footer className="bg-[#0b1830] text-white">
      <div className="">
        <div>
          <Brand light />
        </div>
        <div>
        </div>
        <div>
        </div>
      </div>
      <div className="border-t border-white/10">
        <div className="">
        </div>
      </div>
    </footer>
  );
}

export default function App() {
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
      <Navbar onOpenAuth={setAuthMode} user={user} onSignOut={handleSignOut} />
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
            <section className="bg-white pb-16">
              <div className="page-shell">
                <div className="">
                  <div>
                  </div>
                </div>
              </div>
            </section>
          </>
        )}
      </main>
      <Footer />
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
    </>
  );
}
