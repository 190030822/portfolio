import { useCallback, useEffect, useState } from "react";
import {
  ArrowDown, ArrowRight, ArrowUpRight, BriefcaseBusiness, Check, Code2,
  Download, FileText, Github, Instagram, Linkedin, Menu, Pencil, Plus, X,
} from "lucide-react";
import defaultProfilePhoto from "./karthik.jpg";

const emptyPortfolio = { settings: {}, projects: [], skills: [], resume: { available: false } };
const initialForm = { title: "", description: "", technologies: "", link: "" };
const configuredApiOrigin = import.meta.env.VITE_API_BASE_URL?.trim() || "";
const apiOrigin = configuredApiOrigin
  ? (configuredApiOrigin.startsWith("http://") || configuredApiOrigin.startsWith("https://")
      ? configuredApiOrigin
      : `https://${configuredApiOrigin}`).replace(/\/+$/, "")
  : "";
const apiUrl = (path) => `${apiOrigin}/api${path}`;

async function request(path, { method = "GET", body, credentials } = {}) {
  const isFormData = body instanceof FormData;
  const headers = isFormData ? {} : { "Content-Type": "application/json" };
  if (credentials) headers.Authorization = `Basic ${btoa(`${credentials.username}:${credentials.password}`)}`;
  const response = await fetch(apiUrl(path), {
    method,
    headers,
    body: body === undefined ? undefined : isFormData ? body : JSON.stringify(body),
  });
  if (!response.ok) {
    const message = await response.text();
    const error = new Error(message || `Request failed (${response.status})`);
    error.status = response.status;
    throw error;
  }
  if (response.status === 204) return null;
  return response.json();
}

function App() {
  const [portfolio, setPortfolio] = useState(emptyPortfolio);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [credentials, setCredentials] = useState(null);
  const [modal, setModal] = useState("");
  const [editing, setEditing] = useState(null);
  const [mobileNav, setMobileNav] = useState(false);
  const [notice, setNotice] = useState("");
  const [loginError, setLoginError] = useState("");
  const [uploadingResume, setUploadingResume] = useState(false);
  const [uploadingProfilePhoto, setUploadingProfilePhoto] = useState(false);
  const [profilePhotoVersion, setProfilePhotoVersion] = useState(0);

  const refresh = useCallback(async () => {
    const data = await request("/portfolio");
    setPortfolio(data);
    setError("");
  }, []);

  useEffect(() => {
    refresh()
      .catch((cause) => setError(`Couldn't connect to the portfolio API. ${cause.message}`))
      .finally(() => setLoading(false));
  }, [refresh]);

  useEffect(() => {
    if (!notice) return undefined;
    const timer = window.setTimeout(() => setNotice(""), 3000);
    return () => window.clearTimeout(timer);
  }, [notice]);

  const settings = portfolio.settings || {};
  const authRequest = (path, options = {}) => request(path, { ...options, credentials });
  const emailAddress = settings.email || "hello@yourname.com";
  const mailtoUrl = `mailto:${emailAddress}?subject=${encodeURIComponent("Portfolio inquiry")}`;
  const profilePhotoSrc = portfolio.profilePhoto?.available
    ? `${apiUrl("/portfolio/profile-photo")}?v=${profilePhotoVersion}`
    : defaultProfilePhoto;

  async function signIn(event) {
    event.preventDefault();
    setLoginError("");
    const form = new FormData(event.currentTarget);
    const nextCredentials = {
      username: form.get("username"),
      password: form.get("password"),
    };
    try {
      await request("/admin/session", { credentials: nextCredentials });
      setCredentials(nextCredentials);
      setModal("");
      setNotice("You're signed in as an administrator.");
    } catch (cause) {
      if (cause.status === 401) {
        setLoginError("That username or password didn't work.");
      } else {
        setLoginError(`Couldn't verify your account. ${cause.message}`);
      }
    }
  }

  function signOut() {
    setCredentials(null);
    setNotice("Signed out.");
  }

  async function saveSettings(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = {
      heroEyebrow: form.get("heroEyebrow"),
      heroTitle: form.get("heroTitle"),
      heroAccent: form.get("heroAccent"),
      heroSubtitle: form.get("heroSubtitle"),
      aboutTitle: form.get("aboutTitle"),
      aboutText: form.get("aboutText"),
      contactTitle: form.get("contactTitle"),
      contactText: form.get("contactText"),
      email: form.get("email"),
      location: form.get("location"),
      linkedinUrl: form.get("linkedinUrl"),
      githubUrl: form.get("githubUrl"),
      instagramUrl: form.get("instagramUrl"),
    };
    try {
      await authRequest("/admin/settings", { method: "PUT", body: payload });
      await refresh();
      setModal("");
      setNotice("Portfolio details saved.");
    } catch (cause) {
      setError(cause.message);
    }
  }

  function openProject(project = null) {
    setEditing(project);
    setModal("project");
  }

  async function saveProject(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = {
      title: form.get("title"),
      description: form.get("description"),
      technologies: form.get("technologies"),
      link: form.get("link"),
      repositoryUrl: form.get("repositoryUrl"),
    };
    try {
      const path = editing ? `/admin/projects/${editing.id}` : "/admin/projects";
      await authRequest(path, { method: editing ? "PUT" : "POST", body: payload });
      await refresh();
      setModal("");
      setNotice(editing ? "Project updated." : "Project added.");
    } catch (cause) {
      setError(cause.message);
    }
  }

  async function deleteProject(project) {
    if (!window.confirm(`Remove "${project.title}" from your portfolio?`)) return;
    try {
      await authRequest(`/admin/projects/${project.id}`, { method: "DELETE" });
      await refresh();
      setNotice("Project removed.");
    } catch (cause) {
      setError(cause.message);
    }
  }

  async function saveSkill(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = {
      name: form.get("name"),
      category: form.get("category"),
      level: Number(form.get("level")),
    };
    try {
      await authRequest("/admin/skills", { method: "POST", body: payload });
      await refresh();
      setModal("");
      setNotice("Skill added.");
    } catch (cause) {
      setError(cause.message);
    }
  }

  async function deleteSkill(skill) {
    if (!window.confirm(`Remove "${skill.name}" from your skills?`)) return;
    try {
      await authRequest(`/admin/skills/${skill.id}`, { method: "DELETE" });
      await refresh();
      setNotice("Skill removed.");
    } catch (cause) {
      setError(cause.message);
    }
  }

  async function uploadResume(event) {
    const file = event.currentTarget.files?.[0];
    event.currentTarget.value = "";
    if (!file) return;
    if (file.type !== "application/pdf" && !file.name.toLowerCase().endsWith(".pdf")) {
      setError("Choose a PDF file to upload.");
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      setError("The PDF must be 10 MB or smaller.");
      return;
    }

    const formData = new FormData();
    formData.append("file", file);
    setUploadingResume(true);
    try {
      await authRequest("/admin/resume", { method: "PUT", body: formData });
      await refresh();
      setNotice("Resume uploaded.");
    } catch (cause) {
      setError(cause.message);
    } finally {
      setUploadingResume(false);
    }
  }

  async function uploadProfilePhoto(event) {
    const file = event.currentTarget.files?.[0];
    event.currentTarget.value = "";
    if (!file) return;
    const isJpeg = file.type === "image/jpeg" || /\.(jpe?g)$/i.test(file.name);
    const isPng = file.type === "image/png" || /\.png$/i.test(file.name);
    if (!isJpeg && !isPng) {
      setError("Choose a JPG or PNG image.");
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      setError("The profile photo must be 5 MB or smaller.");
      return;
    }

    const formData = new FormData();
    formData.append("file", file);
    setUploadingProfilePhoto(true);
    try {
      await authRequest("/admin/profile-photo", { method: "PUT", body: formData });
      setProfilePhotoVersion(Date.now());
      await refresh();
      setNotice("Profile photo updated.");
    } catch (cause) {
      setError(cause.message);
    } finally {
      setUploadingProfilePhoto(false);
    }
  }

  function jumpTo(id) {
    setMobileNav(false);
    document.getElementById(id)?.scrollIntoView({ behavior: "smooth" });
  }

  if (loading) {
    return <main className="loading-screen"><span className="loader" />Preparing your portfolio…</main>;
  }

  if (error && portfolio.projects.length === 0 && !portfolio.settings.id) {
    return (
      <main className="connection-error">
        <div className="error-mark"><Code2 size={26} /></div>
        <p className="eyebrow">A QUICK SETUP NOTE</p>
        <h1>Your portfolio is almost ready.</h1>
        <p>{error}</p>
        <button className="button button-dark" onClick={() => { setLoading(true); refresh().catch((cause) => setError(cause.message)).finally(() => setLoading(false)); }}>
          Try again <ArrowRight size={16} />
        </button>
        <span className="error-hint">Start the Spring Boot API and refresh this page.</span>
      </main>
    );
  }

  return (
    <div className="site-shell" style={{ "--accent": settings.accentColor || "#e97852" }}>
      <aside className={`sidebar ${mobileNav ? "sidebar-open" : ""}`}>
        <button className="brand" onClick={() => jumpTo("home")} aria-label="Go to home">
          <span className="brand-mark">Y<span>.</span></span>
          <span className="brand-caption">PERSONAL<br />PORTFOLIO</span>
        </button>
        <button className="mobile-close" onClick={() => setMobileNav(false)} aria-label="Close menu"><X size={20} /></button>
        <div className="side-rule" />
        <p className="nav-label">MENU</p>
        <nav className="main-nav">
          <button className="nav-link active" onClick={() => jumpTo("home")}><span className="nav-index">01</span> Overview</button>
          <button className="nav-link" onClick={() => jumpTo("about")}><span className="nav-index">02</span> About me</button>
          <button className="nav-link" onClick={() => jumpTo("work")}><span className="nav-index">03</span> Selected work</button>
          <button className="nav-link" onClick={() => jumpTo("skills")}><span className="nav-index">04</span> My toolkit</button>
          <button className="nav-link" onClick={() => jumpTo("resume")}><span className="nav-index">05</span> Resume</button>
          <button className="nav-link" onClick={() => jumpTo("contact")}><span className="nav-index">06</span> Get in touch</button>
        </nav>
        <div className="sidebar-bottom">
          <div className="availability"><span className="availability-dot" /> AVAILABLE FOR<br />SELECT PROJECTS</div>
          <div className="side-socials">
            {settings.linkedinUrl && <a href={settings.linkedinUrl} target="_blank" rel="noreferrer" aria-label="LinkedIn"><Linkedin size={16} /></a>}
            {settings.githubUrl && <a href={settings.githubUrl} target="_blank" rel="noreferrer" aria-label="GitHub"><Github size={16} /></a>}
            {settings.instagramUrl && <a href={settings.instagramUrl} target="_blank" rel="noreferrer" aria-label="Instagram"><Instagram size={16} /></a>}
          </div>
          <small>© 2025 YOUR NAME</small>
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <button className="menu-toggle" onClick={() => setMobileNav(true)} aria-label="Open menu"><Menu size={21} /></button>
          <div className="breadcrumb"><span>PORTFOLIO</span><span className="crumb-slash">/</span><span>KARTHIK KOMMURU</span></div>
          <div className="topbar-actions">
            {credentials ? (
              <>
                <span className="admin-indicator"><span /> ADMIN MODE</span>
                <button className="admin-button signed-in" onClick={signOut}>Sign out</button>
              </>
            ) : (
              <button className="admin-button" onClick={() => { setLoginError(""); setModal("login"); }}>Admin login <ArrowUpRight size={14} /></button>
            )}
          </div>
        </header>

        {error && <div className="inline-error"><span>{error}</span><button onClick={() => setError("")} aria-label="Dismiss error"><X size={15} /></button></div>}

        <section className="hero section-wrap" id="home">
          <div className="hero-copy">
            <div className="eyebrow hero-eyebrow"><span className="eyebrow-line" />{settings.heroEyebrow || "INDEPENDENT DESIGNER & DEVELOPER"}</div>
            <h1>{settings.heroTitle || "Making digital feel"}<br /><span className="accent-word">{settings.heroAccent || "more human."}</span></h1>
            <p className="hero-description">{settings.heroSubtitle || "I’m Your Name — a multidisciplinary creator building thoughtful digital experiences, brands, and products for a better-connected world."}</p>
            <div className="hero-actions">
              <button className="button button-dark" onClick={() => jumpTo("work")}>Explore my work <ArrowRight size={16} /></button>
              <a className="text-link" href={mailtoUrl}>Let’s talk <ArrowUpRight size={15} /></a>
            </div>
            <div className="hero-meta"><span><span className="meta-dot" /> BASED IN {settings.location || "BROOKLYN, NY"}</span><span>SCROLL TO EXPLORE <ArrowDown size={13} /></span></div>
          </div>
          <div className="hero-art hero-portrait">
            <img src={profilePhotoSrc} alt="Portrait of Karthik Kommuru" />
            <div className="art-caption"><span>KARTHIK KOMMURU</span><span>SOFTWARE DEVELOPER</span></div>
            {credentials && (
              <label className={`photo-upload ${uploadingProfilePhoto ? "uploading" : ""}`}>
                <Pencil size={13} /> {uploadingProfilePhoto ? "Uploading…" : "Update photo"}
                <input type="file" accept=".jpg,.jpeg,.png,image/jpeg,image/png" onChange={uploadProfilePhoto} disabled={uploadingProfilePhoto} />
              </label>
            )}
          </div>
          {credentials && <button className="widget-edit hero-edit" onClick={() => setModal("settings")}><Pencil size={14} /> Edit hero & widgets</button>}
        </section>

        <section className="intro-strip" id="about">
          <div className="strip-label"><span>01 / A LITTLE INTRO</span><span className="strip-mark">✳</span></div>
          <div className="intro-content">
            <div className="intro-heading"><p className="eyebrow">A BIT ABOUT ME</p><h2>{settings.aboutTitle || "Good work starts with a good question."}</h2></div>
            <div className="intro-text"><p>{settings.aboutText || "I partner with people who care about the details. From the first sketch to the final line of code, I bring a curious mind and a hands-on approach to every challenge."}</p><button className="underlined-link" onClick={() => jumpTo("contact")}>A little more about me <ArrowRight size={15} /></button></div>
          </div>
          {credentials && <button className="widget-edit intro-edit" onClick={() => setModal("settings")}><Pencil size={13} /> Edit widget</button>}
        </section>

        <section className="work-section section-wrap" id="work">
          <div className="section-heading">
            <div><p className="eyebrow">02 / THINGS I’VE MADE</p><h2>Selected <span>work.</span></h2></div>
            <div className="heading-side"><p>A few projects I’ve had the<br />pleasure of putting into the world.</p>{credentials && <button className="button button-outline" onClick={() => openProject()}><Plus size={16} /> Add project</button>}</div>
          </div>
          {portfolio.projects.length ? (
            <div className="project-grid">
              {portfolio.projects.map((project, index) => (
                <article className={`project-card project-card-${index % 4}`} key={project.id}>
                  <div className="project-art">
                    <span className="project-number">0{index + 1}</span>
                    <div className="project-shape"><span>{project.title.slice(0, 1)}</span></div>
                    <span className="project-category">{project.technologies?.split(",")[0] || "SELECTED PROJECT"}</span>
                    {credentials && <div className="project-actions"><button onClick={() => openProject(project)} aria-label={`Edit ${project.title}`}><Pencil size={14} /></button><button onClick={() => deleteProject(project)} aria-label={`Delete ${project.title}`}><X size={15} /></button></div>}
                    {!credentials && project.link && <a className="project-arrow" href={project.link} target="_blank" rel="noreferrer" aria-label={`Open ${project.title}`}><ArrowUpRight size={19} /></a>}
                  </div>
                  <div className="project-info"><div><h3>{project.title}</h3><p>{project.description}</p></div><ArrowUpRight size={17} className="project-info-arrow" /></div>
                  {project.repositoryUrl && <a className="project-repo-link" href={project.repositoryUrl} target="_blank" rel="noreferrer"><Github size={14} /> GitHub repository <ArrowUpRight size={13} /></a>}
                  <div className="project-tags">{project.technologies?.split(",").map((tag) => <span key={tag}>{tag.trim()}</span>)}</div>
                </article>
              ))}
            </div>
          ) : <div className="empty-state"><BriefcaseBusiness size={21} /><p>Your projects will show up here.</p>{credentials && <button className="text-link" onClick={() => openProject()}>Add your first project <ArrowRight size={15} /></button>}</div>}
        </section>

        <section className="skills-section section-wrap" id="skills">
          <div className="skills-heading"><div><p className="eyebrow">03 / MY EVERYDAY TOOLKIT</p><h2>Curiosity, meet <span>craft.</span></h2></div>{credentials && <button className="button button-outline" onClick={() => setModal("skill")}><Plus size={16} /> Add skill</button>}</div>
          <div className="skills-layout">
            <div className="skills-note"><div className="note-star">✳</div><p>A little bit of everything, and a lot of learning along the way.</p><span>ALWAYS EVOLVING ↗</span></div>
            <div className="skill-list">
              {portfolio.skills.map((skill) => (
                <div className="skill-row" key={skill.id}>
                  <span className="skill-name">{skill.name}</span><span className="skill-category">{skill.category}</span>
                  <div className="skill-meter"><span style={{ width: `${Math.min(100, Math.max(0, skill.level))}%` }} /></div><span className="skill-level">{skill.level}%</span>
                  {credentials && <button className="skill-delete" onClick={() => deleteSkill(skill)} aria-label={`Delete ${skill.name}`}><X size={14} /></button>}
                </div>
              ))}
              {portfolio.skills.length === 0 && <div className="empty-state skill-empty"><Code2 size={21} /><p>Your skills will show up here.</p>{credentials && <button className="text-link" onClick={() => setModal("skill")}>Add your first skill <ArrowRight size={15} /></button>}</div>}
            </div>
          </div>
        </section>

        <section className="resume-section" id="resume">
          <div className="resume-inner">
            <div className="resume-copy">
              <p className="eyebrow"><span className="eyebrow-line" />05 / EXPERIENCE AT A GLANCE</p>
              <h2>A little more about <span>my journey.</span></h2>
              <p>Want to see my experience, education, and the details behind my work? Download my resume.</p>
            </div>
            <div className="resume-actions">
              {portfolio.resume?.available ? (
                <a className="button button-dark" href={apiUrl("/portfolio/resume")}>
                  <Download size={16} /> Download resume <ArrowUpRight size={15} />
                </a>
              ) : (
                <div className="resume-unavailable"><FileText size={18} /><span>Resume coming soon</span></div>
              )}
              {credentials && (
                <label className={`button button-outline resume-upload ${uploadingResume ? "uploading" : ""}`}>
                  <Plus size={16} /> {uploadingResume ? "Uploading…" : portfolio.resume?.available ? "Replace PDF" : "Upload PDF"}
                  <input type="file" accept=".pdf,application/pdf" onChange={uploadResume} disabled={uploadingResume} />
                </label>
              )}
            </div>
          </div>
        </section>

        <section className="contact-section" id="contact">
          <div className="contact-inner">
            <p className="eyebrow"><span className="eyebrow-line" />06 / YOUR TURN</p>
            <div className="contact-copy"><h2>{settings.contactTitle || "Have something good in mind?"}</h2><p>{settings.contactText || "I’m always up for a thoughtful conversation, a challenging problem, or a really good cup of coffee."}</p><a className="contact-email" href={mailtoUrl}>{emailAddress}</a></div>
            <a className="contact-cta" href={mailtoUrl} aria-label={`Email ${emailAddress}`}><span>Start a conversation</span><span className="contact-cta-arrow"><ArrowUpRight size={21} /></span></a>
            {credentials && <button className="widget-edit contact-edit" onClick={() => setModal("settings")}><Pencil size={13} /> Edit widget</button>}
          </div>
        </section>

        <footer className="footer"><a className="brand footer-brand" href="#home"><span className="brand-mark">Y<span>.</span></span></a><span>DESIGNED WITH INTENTION. BUILT WITH CURIOSITY.</span><button onClick={() => jumpTo("home")}>BACK TO TOP <ArrowUpRight size={13} /></button></footer>
      </main>

      {mobileNav && <button className="mobile-overlay" onClick={() => setMobileNav(false)} aria-label="Close menu" />}
      {notice && <div className="toast"><Check size={16} />{notice}</div>}
      {modal && <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setModal(""); }}>
        <div className="modal" role="dialog" aria-modal="true">
          <div className="modal-heading"><div><p className="eyebrow">{modal === "login" ? "ADMIN ACCESS" : modal === "settings" ? "MAKE IT YOURS" : modal === "skill" ? "YOUR TOOLKIT" : "SELECTED WORK"}</p><h2>{modal === "login" ? "Welcome back." : modal === "settings" ? "Edit your widgets." : modal === "skill" ? "Add a skill." : editing ? "Edit project." : "Add a project."}</h2></div><button className="modal-close" onClick={() => setModal("")} aria-label="Close"><X size={19} /></button></div>
          {modal === "login" && <form onSubmit={signIn} className="modal-form">
            <p className="form-intro">Sign in to update your projects, skills, and portfolio widgets.</p>
            <label>Username<input name="username" required autoComplete="username" autoFocus /></label>
            <label>Password<input name="password" type="password" required autoComplete="current-password" /></label>
            {loginError && <p className="form-error">{loginError}</p>}
            <button className="button button-dark form-submit">Sign in <ArrowRight size={16} /></button>
          </form>}
          {modal === "settings" && <form onSubmit={saveSettings} className="modal-form modal-form-scroll">
            <div className="form-section-label">INTRO / HERO</div>
            <label>Eyebrow<input name="heroEyebrow" defaultValue={settings.heroEyebrow || "INDEPENDENT DESIGNER & DEVELOPER"} /></label>
            <label>Headline<input name="heroTitle" defaultValue={settings.heroTitle || "Making digital feel"} /></label>
            <label>Accent line<input name="heroAccent" defaultValue={settings.heroAccent || "more human."} /></label>
            <label>Introduction<textarea name="heroSubtitle" rows="3" defaultValue={settings.heroSubtitle || "I’m Your Name — a multidisciplinary creator building thoughtful digital experiences, brands, and products for a better-connected world."} /></label>
            <div className="form-section-label">ABOUT WIDGET</div>
            <label>Heading<input name="aboutTitle" defaultValue={settings.aboutTitle || "Good work starts with a good question."} /></label>
            <label>Text<textarea name="aboutText" rows="3" defaultValue={settings.aboutText || "I partner with people who care about the details. From the first sketch to the final line of code, I bring a curious mind and a hands-on approach to every challenge."} /></label>
            <div className="form-section-label">CONTACT WIDGET</div>
            <label>Heading<input name="contactTitle" defaultValue={settings.contactTitle || "Have something good in mind?"} /></label>
            <label>Text<textarea name="contactText" rows="2" defaultValue={settings.contactText || "I’m always up for a thoughtful conversation, a challenging problem, or a really good cup of coffee."} /></label>
            <div className="form-two-col"><label>Email<input name="email" type="email" defaultValue={settings.email || "hello@yourname.com"} /></label><label>Location<input name="location" defaultValue={settings.location || "BROOKLYN, NY"} /></label></div>
            <div className="form-section-label">SOCIAL PROFILES</div>
            <label>LinkedIn URL<input name="linkedinUrl" type="url" defaultValue={settings.linkedinUrl || ""} placeholder="https://www.linkedin.com/in/your-profile" /></label>
            <label>GitHub URL<input name="githubUrl" type="url" defaultValue={settings.githubUrl || ""} placeholder="https://github.com/your-username" /></label>
            <label>Instagram URL<input name="instagramUrl" type="url" defaultValue={settings.instagramUrl || ""} placeholder="https://www.instagram.com/your-profile" /></label>
            <button className="button button-dark form-submit">Save changes <Check size={16} /></button>
          </form>}
          {modal === "project" && <form onSubmit={saveProject} className="modal-form">
            <label>Project name<input name="title" required defaultValue={editing?.title || ""} placeholder="e.g. Studio North" autoFocus /></label>
            <label>Short description<textarea name="description" required rows="3" defaultValue={editing?.description || ""} placeholder="What did you make, and why?" /></label>
            <label>Tools & skills<input name="technologies" defaultValue={editing?.technologies || ""} placeholder="Branding, React, Product design" /></label>
            <label>Live project URL <span className="optional">(optional)</span><input name="link" type="url" defaultValue={editing?.link || ""} placeholder="https://your-live-project.com" /></label>
            <label>GitHub repository URL <span className="optional">(optional)</span><input name="repositoryUrl" type="url" defaultValue={editing?.repositoryUrl || ""} placeholder="https://github.com/your-username/project" /></label>
            <button className="button button-dark form-submit">{editing ? "Save project" : "Add project"} <ArrowRight size={16} /></button>
          </form>}
          {modal === "skill" && <form onSubmit={saveSkill} className="modal-form">
            <label>Skill<input name="name" required placeholder="e.g. Product design" autoFocus /></label>
            <label>Category<input name="category" required placeholder="e.g. DESIGN" /></label>
            <label>Confidence level <span className="optional">(0–100)</span><input name="level" type="number" min="0" max="100" defaultValue="80" required /></label>
            <button className="button button-dark form-submit">Add skill <Plus size={16} /></button>
          </form>}
        </div>
      </div>}
    </div>
  );
}

export default App;
