import { useState } from "react";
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
      aria-label=""
    >
 
     
    </a>
  );
}

function Button({ children, href, variant = "primary", className = "" }) {
  const styles =
    variant === "primary"
      ? "bg-blue-600 text-white shadow-[0_8px_24px_rgba(36,99,235,0.2)] hover:bg-blue-700"
      : variant === "dark"
        ? "bg-ink text-white hover:bg-slate-800"
        : "border border-slate-200 bg-white text-ink hover:border-blue-200 hover:text-blue-700";

  return (
    <a className={`button ${styles} ${className}`} href={href}>
      {children}
    </a>
  );
}

function Navbar() {
  const [menuOpen, setMenuOpen] = useState(false);
  const links = [
    ["Features", "#features"],
    ["Technology", "#technology"],
    ["Performance", "#performance"],
    ["About", "#about"],
  ];

  return (
    <header className="fixed inset-x-0 top-0 z-50 border-b border-slate-200/70 bg-white/85 backdrop-blur-xl">
      <nav className="page-shell flex h-[76px] items-center justify-between" aria-label="Main navigation">
        <Brand />
        <div className="hidden items-center gap-8 md:flex">
          <a className="nav-link" href="#home">Home</a>
          {links.map(([label, href]) => (
            <a className="nav-link" href={href} key={label}>{label}</a>
          ))}
        </div>
        <div className="hidden items-center gap-3 md:flex">
          <Button href="#about" variant="outline" className="!px-4 !py-2.5">Login</Button>
          <Button href="#features" className="!px-4 !py-2.5">Get started <ArrowRight size={15} /></Button>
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
            {[["Home", "#home"], ...links].map(([label, href]) => (
              <a className="rounded-lg px-3 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50" href={href} key={label} onClick={() => setMenuOpen(false)}>
                {label}
              </a>
            ))}
            <div className="mt-2 flex gap-2">
              <Button href="#about" variant="outline" className="flex-1">Login</Button>
              <Button href="#features" className="flex-1">Get started <ArrowRight size={15} /></Button>
            </div>
          </div>
        </div>
      )}
    </header>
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

function DashboardPreview() {
  return (
    
      <div className="">
        
        <div className="">
          <div className="">
            <div className="">
              <div>
              
              </div>
             
            </div>
            <div className="">
              <span className="">
               
              </span>
              
            </div>
          </div>
          <div className="">
            <div className="">
            
              
            </div>

           
          </div>
          <div className="">
            <div className="">
             
            </div>
          
          </div>
        </div>
        <div className="">
          <div className="">
            <div className="">
              <div>
               
              </div>
             
            </div>
            <div className="">
              <div className="" />
             
            
            </div>
          
          </div>
          <div className="">
            <div className="">
             
            </div>
          
          </div>
        </div>
      </div>
     
   
  );
}

  function Hero() {
    return (
      <section className="hero-grid relative overflow-hidden pb-20 pt-[128px] sm:pb-24 sm:pt-36 lg:pb-28 lg:pt-[166px]" id="home">
        <div className="page-shell relative z-10 grid items-center gap-14 lg:grid-cols-[0.94fr_1.06fr] lg:gap-10">
          <motion.div initial="hidden" animate="visible" variants={reveal} className="max-w-[600px]">
            <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-blue-100 bg-white/80 px-3.5 py-2 text-[11px] font-semibold tracking-wide text-blue-700 shadow-sm">
              <Sparkles size={14} /> TRANSACTION MANAGEMENT, REIMAGINED
            </div>
            <h1 className="font-display text-[42px] font-extrabold leading-[1.08] tracking-[-0.055em] text-ink sm:text-[55px] lg:text-[61px]">
              Banking System...
              <span className="mt-1 block bg-gradient-to-r from-blue-600 via-blue-500 to-indigo-500 bg-clip-text text-transparent">
            Build for your financial operations    
              </span>
            </h1>
        
            <div className="mt-9 flex flex-wrap items-center gap-x-6 gap-y-3 text-[11px] font-medium text-slate-500">
              <span className="flex items-center gap-2"> Transaction </span>
              <span className="flex items-center gap-2">Handle payments</span>
            </div> 
          </motion.div>
          <DashboardPreview />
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
    <section className="section-pad bg-white" id="features">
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
  return (
    <>
      <Navbar />
      <main>
        <Hero />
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
      </main>
      <Footer />
    </>
  );
}
