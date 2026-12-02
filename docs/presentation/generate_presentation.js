/**
 * AURORA LEDGER - Final Academic Presentation Generator (Executive Light Porcelain Edition)
 * Academic Project Title: Automated Right to Be Forgotten Compliance Engine
 * Implementation Moniker: AURORA LEDGER
 * Generates docs/presentation/AURORA_LEDGER_Final_Presentation.pptx
 * 14 Widescreen (16:9) slides strictly verified against actual project source code, database objects, and test evidence.
 */

const path = require('path');
const fs = require('fs');

// Resolve pptxgenjs from local node_modules, scratch cache, or brain backup
let PptxGen;
const possiblePaths = [
  'pptxgenjs',
  path.join(__dirname, '..', '..', 'scratch', 'node_modules', 'pptxgenjs'),
  path.join(process.env.USERPROFILE || 'C:\\Users\\LENOVO', '.gemini', 'antigravity', 'brain', '8966d119-d3ae-4707-8e4d-5e1a4cb94572', 'backup_before_cleanup', 'scratch', 'node_modules', 'pptxgenjs')
];

for (const p of possiblePaths) {
  try {
    PptxGen = require(p);
    if (PptxGen) break;
  } catch (e) {
    // continue searching
  }
}

if (!PptxGen) {
  console.error('\n[AURORA LEDGER] Error: "pptxgenjs" dependency could not be resolved.');
  console.error('Searched paths:');
  possiblePaths.forEach(p => console.error('  - ' + p));
  process.exit(1);
}

const pres = new PptxGen();
pres.layout = 'LAYOUT_16x9';
pres.author = 'B.Tech Capstone Project Team';
pres.company = 'Department of Computer Science & Engineering | VIT Pune';
pres.title = 'Automated Right to Be Forgotten Compliance Engine';
pres.subject = 'B.Tech Capstone Project Presentation - Computer Science & Engineering / CS & AI';

// --- Executive Light Porcelain & Indigo Palette ---
const C = {
  BG: 'F8FAFC',           // Porcelain base
  DARK_BG: '0F172A',      // Slate-900 (for Title Slide)
  CARD_BG: 'FFFFFF',      // Pure white card surfaces
  BORDER: 'E2E8F0',       // Slate-200 border
  BORDER_DARK: '334155',  // Slate-700
  TEXT_MAIN: '0F172A',    // Slate-900
  TEXT_MUTED: '475569',   // Slate-600
  TEXT_LIGHT: '94A3B8',   // Slate-400
  TEXT_WHITE: 'FFFFFF',
  INDIGO: '4F46E5',       // Primary Indigo (Brand)
  INDIGO_LIGHT: 'EEF2FF', // Indigo-50
  INDIGO_BORDER: 'C7D2FE',// Indigo-200
  BLUE: '2563EB',         // Accent Blue
  BLUE_LIGHT: 'EFF6FF',
  BLUE_BORDER: 'BFDBFE',
  GREEN: '059669',        // Emerald-600
  GREEN_LIGHT: 'ECFDF5',  // Emerald-50
  GREEN_BORDER: 'A7F3D0', // Emerald-200
  AMBER: 'D97706',        // Amber-600
  AMBER_LIGHT: 'FFFBEB',  // Amber-50
  AMBER_BORDER: 'FDE68A', // Amber-200
  PURPLE: '7C3AED',       // Violet-600
  PURPLE_LIGHT: 'F5F3FF', // Violet-50
  PURPLE_BORDER: 'DDD6FE',// Violet-200
  RED: 'DC2626',          // Rose/Red-600
  RED_LIGHT: 'FEF2F2',    // Red-50
  RED_BORDER: 'FECACA',   // Red-200
  TABLE_HEADER: '0F172A'  // Slate-900
};

const FONT_TITLE = 'Segoe UI';
const FONT_BODY = 'Segoe UI';

// Helper: Standard Slide Header
function addHeader(slide, category, title, subtitle) {
  slide.addShape(pres.ShapeType.roundRect, {
    x: 0.8, y: 0.35, w: category.length * 0.08 + 0.45, h: 0.26,
    fill: { color: C.INDIGO_LIGHT },
    line: { color: C.INDIGO_BORDER, width: 1 }
  });
  slide.addText(category.toUpperCase(), {
    x: 0.8, y: 0.35, w: category.length * 0.08 + 0.45, h: 0.26,
    fontFace: FONT_BODY, fontSize: 7.5, bold: true, color: C.INDIGO,
    align: 'center', valign: 'middle'
  });

  slide.addText(title, {
    x: 0.8, y: 0.65, w: 8.4, h: 0.40,
    fontFace: FONT_TITLE, fontSize: 17, bold: true, color: C.TEXT_MAIN,
    valign: 'top'
  });

  slide.addText(subtitle, {
    x: 0.8, y: 1.05, w: 8.4, h: 0.25,
    fontFace: FONT_BODY, fontSize: 9.5, color: C.TEXT_MUTED,
    valign: 'top'
  });

  slide.addShape(pres.ShapeType.line, {
    x: 0.8, y: 1.32, w: 8.4, h: 0.0,
    line: { color: C.BORDER, width: 1 }
  });
}

// Helper: Standard Slide Footer
function addFooter(slide, slideNum, totalSlides = 14) {
  slide.addText('Automated Right to Be Forgotten Compliance Engine (AURORA LEDGER) | Department of CSE, VIT Pune', {
    x: 0.8, y: 5.25, w: 6.2, h: 0.25,
    fontFace: FONT_BODY, fontSize: 7.5, color: C.TEXT_LIGHT, valign: 'middle'
  });
  slide.addText(`B.Tech Capstone Presentation | Slide ${slideNum} of ${totalSlides}`, {
    x: 7.0, y: 5.25, w: 2.2, h: 0.25,
    fontFace: FONT_BODY, fontSize: 7.5, color: C.TEXT_LIGHT, align: 'right', valign: 'middle'
  });
}

// Helper: Card Container
function addCard(slide, x, y, w, h, bg = C.CARD_BG, border = C.BORDER) {
  slide.addShape(pres.ShapeType.roundRect, {
    x, y, w, h,
    fill: { color: bg },
    line: { color: border, width: 1 }
  });
}

// ==========================================
// SLIDE 1: TITLE SLIDE (Academic Title Prominent)
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.DARK_BG };

  s.addShape(pres.ShapeType.roundRect, {
    x: 1.0, y: 0.50, w: 8.0, h: 0.32,
    fill: { color: '1E293B' },
    line: { color: '334155', width: 1 }
  });
  s.addText('B.TECH CAPSTONE PROJECT | COMPUTER SCIENCE & ENGINEERING / CS & AI | VIT PUNE', {
    x: 1.0, y: 0.50, w: 8.0, h: 0.32,
    fontFace: FONT_BODY, fontSize: 8, bold: true, color: '818CF8',
    align: 'center', valign: 'middle'
  });

  // Academic Project Title (Primary Heading)
  s.addText('Automated Right to Be Forgotten\nCompliance Engine', {
    x: 1.0, y: 0.95, w: 8.0, h: 0.85,
    fontFace: FONT_TITLE, fontSize: 26, bold: true, color: C.TEXT_WHITE
  });

  // Implementation Moniker & Subtitle
  s.addText('AURORA LEDGER: Enterprise Data Governance, Statutory Retention Enforcement & Immutable Audit Trails in Oracle Relational Databases', {
    x: 1.0, y: 1.90, w: 8.0, h: 0.45,
    fontFace: FONT_BODY, fontSize: 10.5, color: 'C7D2FE'
  });

  const stats = [
    { label: 'DATABASE KERNEL', val: 'Oracle 26ai Free', desc: 'PKG_COMPLIANCE_ENGINE, PKG_RULE_MANAGER, PKG_AUDIT' },
    { label: 'BACKEND SERVICES', val: 'Java 11 SE', desc: 'Zero-Framework HttpServer, DAO Architecture, 25 APIs' },
    { label: 'CLIENT EXPERIENCE', val: 'Dual Web Portals', desc: 'User Privacy & Admin Console (Executive Light Porcelain)' },
    { label: 'VERIFIED EVIDENCE', val: '439 Tests (100%)', desc: '371 Backend/Regression Tests, 68 Frontend, 39 Smoke' }
  ];

  stats.forEach((st, idx) => {
    const x = 1.0 + idx * 2.05;
    s.addShape(pres.ShapeType.roundRect, {
      x, y: 2.65, w: 1.95, h: 1.45,
      fill: { color: '1E293B' },
      line: { color: '334155', width: 1 }
    });
    s.addText(st.label, {
      x: x + 0.1, y: 2.75, w: 1.75, h: 0.22,
      fontFace: FONT_BODY, fontSize: 7, bold: true, color: '94A3B8'
    });
    s.addText(st.val, {
      x: x + 0.1, y: 3.00, w: 1.75, h: 0.38,
      fontFace: FONT_TITLE, fontSize: 12, bold: true, color: C.TEXT_WHITE
    });
    s.addText(st.desc, {
      x: x + 0.1, y: 3.42, w: 1.75, h: 0.58,
      fontFace: FONT_BODY, fontSize: 7.5, color: 'A5B4FC'
    });
  });

  s.addShape(pres.ShapeType.line, {
    x: 1.0, y: 4.35, w: 8.0, h: 0.0,
    line: { color: '334155', width: 1 }
  });
  s.addText('Institution: Department of Computer Science & Engineering, VIT Pune | Branch: Computer Science & Engineering / CS & AI', {
    x: 1.0, y: 4.50, w: 8.0, h: 0.30,
    fontFace: FONT_BODY, fontSize: 8.5, color: '94A3B8'
  });
}

// ==========================================
// SLIDE 2: PROBLEM STATEMENT & INDUSTRY CONFLICT
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Problem Statement & Industry Conflict',
    'The Right to Erasure Dilemma: Privacy vs Legal Retention',
    'Reconciling GDPR Article 17 erasure rights with mandatory statutory data retention and legal holds');
  addFooter(s, 2);

  const cards = [
    {
      title: 'The Privacy Mandate (GDPR Art. 17)',
      badge: 'MANDATORY ERASURE',
      badgeBg: C.RED_LIGHT, badgeColor: C.RED, borderColor: C.RED_BORDER,
      bullets: [
        'Data subjects hold the legal right to request erasure of personal data without undue delay.',
        'Non-compliance triggers severe regulatory fines under GDPR (up to €20M or 4% of annual global turnover).',
        'Modern enterprise schemas contain personal data distributed across profiles, histories, and logs.',
        'Users require transparent tracking of deletion requests and clear explanations for retained items.'
      ]
    },
    {
      title: 'Overriding Statutory Retentions',
      badge: 'LEGAL OVERRIDES',
      badgeBg: C.AMBER_LIGHT, badgeColor: C.AMBER, borderColor: C.AMBER_BORDER,
      bullets: [
        'Commercial & Tax Compliance: Tax regulations mandate multi-year retention for financial transactions (e.g. 730 days).',
        'Judicial Legal Holds: Court orders and regulatory investigations freeze data against alteration or deletion.',
        'Direct Deletion Hazard: Naive hard deletion (DELETE FROM) destroys evidentiary records, causing illegal spoliation.',
        'Conflict: Deleting too much violates statutory retention; deleting too little breaches privacy rights.'
      ]
    },
    {
      title: 'The Relational Architecture Failure',
      badge: 'DATABASE FRAGILITY',
      badgeBg: C.INDIGO_LIGHT, badgeColor: C.INDIGO, borderColor: C.INDIGO_BORDER,
      bullets: [
        'Broken Foreign Keys: Hard deletes break referential integrity across relational schemas and reporting pipelines.',
        'Fragmented Logic: Deletion logic scattered across application middleware rather than the authoritative database.',
        'Lack of Auditability: Unstructured logs cannot prove to regulators why data was purged or retained.',
        'All-or-Nothing Flaw: Inability to evaluate data at fine-grained category levels (e.g. purge wishlist, keep invoices).'
      ]
    }
  ];

  cards.forEach((c, idx) => {
    const x = 0.8 + idx * 2.88;
    addCard(s, x, 1.48, 2.70, 3.60, C.CARD_BG, c.borderColor);

    s.addShape(pres.ShapeType.roundRect, {
      x: x + 0.15, y: 1.62, w: 1.4, h: 0.24,
      fill: { color: c.badgeBg }, line: { color: c.borderColor, width: 1 }
    });
    s.addText(c.badge, {
      x: x + 0.15, y: 1.62, w: 1.4, h: 0.24,
      fontFace: FONT_BODY, fontSize: 7, bold: true, color: c.badgeColor,
      align: 'center', valign: 'middle'
    });

    s.addText(c.title, {
      x: x + 0.15, y: 1.95, w: 2.40, h: 0.48,
      fontFace: FONT_TITLE, fontSize: 11, bold: true, color: C.TEXT_MAIN
    });

    const textItems = c.bullets.map(b => ({
      text: b + '\n',
      options: { bullet: true, fontFace: FONT_BODY, fontSize: 8.2, color: C.TEXT_MUTED, lineSpacing: 15 }
    }));
    s.addText(textItems, {
      x: x + 0.15, y: 2.45, w: 2.40, h: 2.50, valign: 'top'
    });
  });
}

// ==========================================
// SLIDE 3: PROJECT OBJECTIVES & ARCHITECTURE PRINCIPLES
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Project Objectives & Architecture Principles',
    'Project Objectives: Engineering a Verifiable Compliance Platform',
    'Core architectural pillars designed to eliminate data corruption and compliance ambiguity');
  addFooter(s, 3);

  const pillars = [
    {
      num: '01', title: 'Authoritative Database Rule Kernel',
      tag: 'CENTRALIZED PL/SQL KERNEL',
      color: C.INDIGO, bg: C.INDIGO_LIGHT, border: C.INDIGO_BORDER,
      points: [
        'Move compliance logic out of fragile application layers into Oracle 26ai stored packages.',
        'Implement PKG_COMPLIANCE_ENGINE, PKG_RULE_MANAGER, and PKG_AUDIT directly within the database schema.',
        'Enforce atomic validation of retention rules and legal holds at the database persistence tier.'
      ]
    },
    {
      num: '02', title: 'Granular Multi-Item Evaluation',
      tag: 'CATEGORY DECOMPOSITION',
      color: C.PURPLE, bg: C.PURPLE_LIGHT, border: C.PURPLE_BORDER,
      points: [
        'Decompose bulk deletion requests into discrete personal data categories (Identity, Browsing, Orders, Wishlist).',
        'Evaluate each category item independently against active legal holds and statutory retention windows.',
        'Support nuanced decisions: Approve expired items for purge while legally preserving protected items.'
      ]
    },
    {
      num: '03', title: 'Safe Dry-Run Simulation & Soft-Purge',
      tag: 'NON-DESTRUCTIVE EXECUTION',
      color: C.GREEN, bg: C.GREEN_LIGHT, border: C.GREEN_BORDER,
      points: [
        'Two-Stage Workflow: Preview impact via risk-free Dry-Run Simulation before committing live changes.',
        'Field-Level Soft-Purge: Anonymize personal data by updating DATA_VALUE to [PURGED_RTBF_VERIFIED] and IS_PURGED = 1.',
        'Zero Constraint Breakage: Maintain foreign keys, referential integrity, and relational structure for downstream reporting.'
      ]
    },
    {
      num: '04', title: 'Immutable Compliance Audit Trail',
      tag: 'AUDIT INTEGRITY',
      color: C.AMBER, bg: C.AMBER_LIGHT, border: C.AMBER_BORDER,
      points: [
        'Centralized audit logging via PKG_AUDIT recording all compliance decisions and rule transitions.',
        'Trigger-Enforced Immutability: TRG_AUDIT_LOGS_IMMUTABLE blocks UPDATE/DELETE on AUDIT_LOGS with ORA-20050.',
        'Automatic Policy Auditing: TRG_RETENTION_RULES_AUDIT and TRG_LEGAL_HOLDS_AUDIT record policy modifications.'
      ]
    }
  ];

  pillars.forEach((p, idx) => {
    const col = idx % 2;
    const row = Math.floor(idx / 2);
    const x = 0.8 + col * 4.32;
    const y = 1.48 + row * 1.82;
    const w = 4.12;
    const h = 1.68;

    addCard(s, x, y, w, h, C.CARD_BG, p.border);

    s.addShape(pres.ShapeType.roundRect, {
      x: x + 0.15, y: y + 0.12, w: 0.40, h: 0.28,
      fill: { color: p.color }
    });
    s.addText(p.num, {
      x: x + 0.15, y: y + 0.12, w: 0.40, h: 0.28,
      fontFace: FONT_TITLE, fontSize: 10, bold: true, color: C.TEXT_WHITE,
      align: 'center', valign: 'middle'
    });

    s.addText(p.tag, {
      x: x + 0.62, y: y + 0.14, w: 3.3, h: 0.24,
      fontFace: FONT_BODY, fontSize: 7.5, bold: true, color: p.color
    });

    s.addText(p.title, {
      x: x + 0.15, y: y + 0.42, w: 3.8, h: 0.28,
      fontFace: FONT_TITLE, fontSize: 10.5, bold: true, color: C.TEXT_MAIN
    });

    const textItems = p.points.map(pt => ({
      text: pt + '\n',
      options: { bullet: true, fontFace: FONT_BODY, fontSize: 7.8, color: C.TEXT_MUTED, lineSpacing: 14 }
    }));
    s.addText(textItems, {
      x: x + 0.15, y: y + 0.70, w: 3.8, h: 0.90, valign: 'top'
    });
  });
}

// ==========================================
// SLIDE 4: COMPARATIVE ARCHITECTURAL ANALYSIS
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Comparative Architectural Analysis',
    'Existing Systems vs Proposed Compliance Engine Solution',
    'Systematic comparison against conventional industry data deletion and privacy practices');
  addFooter(s, 4);

  const headers = [
    { text: 'EVALUATION CRITERIA', options: { fill: C.TABLE_HEADER, color: C.TEXT_WHITE, bold: true, fontSize: 8.5 } },
    { text: 'CONVENTIONAL APPROACH', options: { fill: C.TABLE_HEADER, color: C.TEXT_WHITE, bold: true, fontSize: 8.5 } },
    { text: 'PROPOSED ENGINE SOLUTION', options: { fill: C.TABLE_HEADER, color: 'C7D2FE', bold: true, fontSize: 8.5 } },
    { text: 'ARCHITECTURAL ADVANTAGE', options: { fill: C.TABLE_HEADER, color: 'A7F3D0', bold: true, fontSize: 8.5 } }
  ];

  const rows = [
    [
      { text: 'Logic Placement', options: { bold: true, fontSize: 7.8 } },
      { text: 'Ad-hoc backend scripts, cron jobs, or ORM cascade delete hooks.', options: { fontSize: 7.8 } },
      { text: 'Oracle 26ai PL/SQL Stored Packages (PKG_COMPLIANCE_ENGINE).', options: { bold: true, color: C.INDIGO, fontSize: 7.8 } },
      { text: 'Centralized, ACID-compliant database kernel enforcement.', options: { color: C.GREEN, fontSize: 7.8 } }
    ],
    [
      { text: 'Erasure Mechanism', options: { bold: true, fontSize: 7.8 } },
      { text: 'Hard DELETE FROM table queries; triggers foreign key failures.', options: { fontSize: 7.8 } },
      { text: 'Soft-purge via redaction ([PURGED_RTBF_VERIFIED], IS_PURGED=1).', options: { bold: true, color: C.INDIGO, fontSize: 7.8 } },
      { text: 'Zero broken foreign keys; relational integrity and analytics preserved.', options: { color: C.GREEN, fontSize: 7.8 } }
    ],
    [
      { text: 'Legal Hold Handling', options: { bold: true, fontSize: 7.8 } },
      { text: 'Blanket refusal or accidental deletion of legally protected data.', options: { fontSize: 7.8 } },
      { text: 'Granular category evaluation against active LEGAL_HOLDS.', options: { bold: true, color: C.INDIGO, fontSize: 7.8 } },
      { text: 'Resolves conflicting legal obligations item-by-item with zero spoliation.', options: { color: C.GREEN, fontSize: 7.8 } }
    ],
    [
      { text: 'Execution Safety', options: { bold: true, fontSize: 7.8 } },
      { text: 'Direct unverified database execution without impact preview.', options: { fontSize: 7.8 } },
      { text: 'Two-stage model: Dry-Run Simulation (dryRun=true) vs Live Soft-Purge.', options: { bold: true, color: C.INDIGO, fontSize: 7.8 } },
      { text: 'Prevents accidental data loss; operators review projected impact first.', options: { color: C.GREEN, fontSize: 7.8 } }
    ],
    [
      { text: 'Audit Defensibility', options: { bold: true, fontSize: 7.8 } },
      { text: 'Volatile application text logs prone to tampering and loss.', options: { fontSize: 7.8 } },
      { text: 'Append-only AUDIT_LOGS table protected by TRG_AUDIT_LOGS_IMMUTABLE.', options: { bold: true, color: C.INDIGO, fontSize: 7.8 } },
      { text: 'Immutable audit trail; attempts to UPDATE/DELETE raise ORA-20050.', options: { color: C.GREEN, fontSize: 7.8 } }
    ],
    [
      { text: 'Framework Overhead', options: { bold: true, fontSize: 7.8 } },
      { text: 'Heavyweight stacks (Spring Boot, Hibernate, 100+ dependencies).', options: { fontSize: 7.8 } },
      { text: 'Zero-framework Java 11 HttpServer + Vanilla Web Standards.', options: { bold: true, color: C.INDIGO, fontSize: 7.8 } },
      { text: 'Fast sub-second startup, low memory footprint, zero framework CVEs.', options: { color: C.GREEN, fontSize: 7.8 } }
    ]
  ];

  const tableData = [headers, ...rows];

  s.addTable(tableData, {
    x: 0.8, y: 1.48, w: 8.4,
    colW: [1.3, 2.3, 2.5, 2.3],
    rowH: [0.32, 0.48, 0.48, 0.48, 0.48, 0.48, 0.48],
    border: { pt: 0.5, color: C.BORDER },
    fontFace: FONT_BODY,
    valign: 'middle'
  });
}

// ==========================================
// SLIDE 5: TECHNOLOGY STACK & ARCHITECTURE
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Technology Stack & Runtime Architecture',
    'Technology Stack: Minimalist, Resilient, Zero-Framework',
    'Eliminating dependency bloat, framework CVE vulnerabilities, and deployment friction');
  addFooter(s, 5);

  const tiers = [
    {
      title: 'Database Tier (Oracle 26ai)',
      subtitle: 'Authoritative Persistence & Governance',
      tag: 'ORACLE FREEPDB1',
      tagColor: C.RED, tagBg: C.RED_LIGHT,
      items: [
        'Oracle AI Database 26ai Free (FREEPDB1) with dedicated AURORA_APP schema.',
        'Authoritative PL/SQL Packages: PKG_COMPLIANCE_ENGINE, PKG_RULE_MANAGER, and PKG_AUDIT.',
        'Audit & Governance Triggers: TRG_AUDIT_LOGS_IMMUTABLE (ORA-20050), TRG_RETENTION_RULES_AUDIT, TRG_LEGAL_HOLDS_AUDIT.',
        'Strict Schema Separation: Isolated from production enterprise tables (CP_PROJECT, 100% untouched).',
        '62 Valid Database Objects: 8 core tables, 6 views, 3 stored packages, triggers, sequences.'
      ]
    },
    {
      title: 'Backend Tier (Pure Java 11)',
      subtitle: 'Micro-Engine REST Services',
      tag: 'ZERO FRAMEWORKS',
      tagColor: C.INDIGO, tagBg: C.INDIGO_LIGHT,
      items: [
        'Built-in com.sun.net.httpserver.HttpServer running on port 8080 (0 third-party web frameworks).',
        'Oracle JDBC Driver (ojdbc11.jar) loaded via ConnectionFactory with 3-second login timeout.',
        'Data Access Object (DAO) Pattern: UserDao, UserPortalDao, AdminPortalDao with parameter binding.',
        'Security & Session Management: 64-character token-based auth with Anti-IDOR user boundary checks.',
        '18 Canonical Endpoints + 7 Aliases: 25 total handled route mappings across Auth, User, and Admin.'
      ]
    },
    {
      title: 'Frontend Tier (Vanilla Web)',
      subtitle: 'Executive Light Porcelain Portals',
      tag: 'HTML5 / CSS3 / ES6+',
      tagColor: C.GREEN, tagBg: C.GREEN_LIGHT,
      items: [
        'Executive Light Porcelain Design System: Pure HTML5, Glassmorphic CSS3 styling, modular ES6+ JavaScript.',
        'Zero Build Overhead: No Webpack, Vite, Node runtime, or npm package dependencies in production.',
        'Dual Responsive Desktop Portals: Tailored for standard 1366x768 (laptop) & 1920x1080 (FHD) displays.',
        'Role-Based Hub: Seamless switching between Consumer Persona (Evan Mixed) and Compliance Admin (Marcus Vance).',
        'Resilient Client: Live REST communication with robust error states and visual feedback toasts.'
      ]
    }
  ];

  tiers.forEach((t, idx) => {
    const x = 0.8 + idx * 2.88;
    addCard(s, x, 1.48, 2.70, 3.60, C.CARD_BG, C.BORDER);

    s.addShape(pres.ShapeType.roundRect, {
      x: x + 0.15, y: 1.62, w: 1.5, h: 0.24,
      fill: { color: t.tagBg }, line: { color: C.BORDER, width: 1 }
    });
    s.addText(t.tag, {
      x: x + 0.15, y: 1.62, w: 1.5, h: 0.24,
      fontFace: FONT_BODY, fontSize: 7, bold: true, color: t.tagColor,
      align: 'center', valign: 'middle'
    });

    s.addText(t.title, {
      x: x + 0.15, y: 1.95, w: 2.40, h: 0.32,
      fontFace: FONT_TITLE, fontSize: 10.5, bold: true, color: C.TEXT_MAIN
    });
    s.addText(t.subtitle, {
      x: x + 0.15, y: 2.27, w: 2.40, h: 0.22,
      fontFace: FONT_BODY, fontSize: 7.5, color: C.TEXT_MUTED
    });

    const textItems = t.items.map(it => ({
      text: it + '\n',
      options: { bullet: true, fontFace: FONT_BODY, fontSize: 7.8, color: C.TEXT_MUTED, lineSpacing: 14 }
    }));
    s.addText(textItems, {
      x: x + 0.15, y: 2.52, w: 2.40, h: 2.45, valign: 'top'
    });
  });
}

// ==========================================
// SLIDE 6: MULTI-TIER SYSTEM ARCHITECTURE
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'System Architecture & Data Flow',
    'Multi-Tier System Architecture & Separation of Concerns',
    'End-to-end request lifecycle across Presentation, Service, and Persistence tiers');
  addFooter(s, 6);

  const tiers = [
    {
      tier: 'TIER 1: PRESENTATION & CLIENT LAYER (PORT 3000)',
      color: C.INDIGO, bg: C.INDIGO_LIGHT, border: C.INDIGO_BORDER,
      boxes: [
        { name: 'Application Hub', desc: 'http://127.0.0.1:3000/index.html\nRole Router & Persona Switcher' },
        { name: 'User Privacy Portal', desc: 'http://127.0.0.1:3000/user-portal/index.html\nCategory Footprint & Request Tracking' },
        { name: 'Compliance Admin Console', desc: 'http://127.0.0.1:3000/admin-panel/index.html\nExecutive KPIs, Dry-Run & Audit Log' }
      ]
    },
    {
      tier: 'TIER 2: APPLICATION SERVICE & REST API (JAVA 11 HTTP SERVER :8080)',
      color: C.PURPLE, bg: C.PURPLE_LIGHT, border: C.PURPLE_BORDER,
      boxes: [
        { name: 'AuroraHttpServer & Auth', desc: 'SessionManager (64-char hex Bearer tokens), RateLimiter, PasswordVerifier' },
        { name: 'Handlers & Anti-IDOR Isolation', desc: 'HealthHandler, AuthHandler, UserPortalHandler, AdminPortalHandler' },
        { name: 'ConnectionFactory & DAOs', desc: 'Direct JDBC via DriverManager (3s timeout), UserDao, UserPortalDao, AdminPortalDao' }
      ]
    },
    {
      tier: 'TIER 3: PERSISTENCE & GOVERNANCE KERNEL (ORACLE 26ai FREEPDB1)',
      color: C.GREEN, bg: C.GREEN_LIGHT, border: C.GREEN_BORDER,
      boxes: [
        { name: 'PL/SQL Kernel Packages', desc: 'PKG_COMPLIANCE_ENGINE (evaluate, process)\nPKG_RULE_MANAGER (rules, holds), PKG_AUDIT' },
        { name: 'AURORA_APP Schema (8 Tables)', desc: 'APP_USERS, DATA_CATEGORIES, USER_DATA,\nRETENTION_RULES, LEGAL_HOLDS, REQUESTS, ITEMS, AUDIT' },
        { name: 'Isolated External Schema', desc: 'CP_PROJECT (7 tables, 102 rows, 49 objects)\nStrictly Read-Only & 100% Untouched' }
      ]
    }
  ];

  tiers.forEach((t, idx) => {
    const y = 1.48 + idx * 1.22;
    addCard(s, 0.8, y, 8.4, 1.10, C.CARD_BG, t.border);

    s.addShape(pres.ShapeType.roundRect, {
      x: 0.95, y: y + 0.12, w: 8.1, h: 0.22,
      fill: { color: t.bg }, line: { color: t.border, width: 1 }
    });
    s.addText(t.tier, {
      x: 1.05, y: y + 0.12, w: 7.9, h: 0.22,
      fontFace: FONT_BODY, fontSize: 7.5, bold: true, color: t.color, valign: 'middle'
    });

    t.boxes.forEach((b, bIdx) => {
      const bx = 0.95 + bIdx * 2.74;
      s.addShape(pres.ShapeType.roundRect, {
        x: bx, y: y + 0.40, w: 2.62, h: 0.60,
        fill: { color: C.BG }, line: { color: C.BORDER, width: 1 }
      });
      s.addText(b.name, {
        x: bx + 0.08, y: y + 0.44, w: 2.46, h: 0.20,
        fontFace: FONT_TITLE, fontSize: 8.5, bold: true, color: C.TEXT_MAIN
      });
      s.addText(b.desc, {
        x: bx + 0.08, y: y + 0.64, w: 2.46, h: 0.32,
        fontFace: FONT_BODY, fontSize: 7, color: C.TEXT_MUTED
      });
    });
  });
}

// ==========================================
// SLIDE 7: DATABASE DESIGN: 8 CORE TABLES
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Database Design & Data Dictionary',
    'Relational Schema: 8 Core Tables & Entity Relationships',
    'Approved 8-table relational schema engineered for compliance tracking, legal holds, and audit integrity');
  addFooter(s, 7);

  const tables = [
    { name: 'APP_USERS', pk: 'USER_ID', fk: '-', desc: 'Master directory of application users and privacy compliance officers (10 rows in baseline).' },
    { name: 'DATA_CATEGORIES', pk: 'CATEGORY_CODE', fk: '-', desc: 'Normalized lookup catalog defining 9 personal data classifications, default retention, and sensitivity.' },
    { name: 'USER_DATA', pk: 'DATA_ID', fk: 'USER_ID -> APP_USERS', desc: 'Personal data records subject to erasure (18 rows in baseline, IS_PURGED=0, preserves relational structure).' },
    { name: 'RETENTION_RULES', pk: 'RULE_ID', fk: 'CATEGORY_CODE -> DATA_CATEGORIES', desc: 'Statutory retention duration policies per personal data category (9 active rules in baseline; WISHLIST=3d).' },
    { name: 'LEGAL_HOLDS', pk: 'HOLD_ID', fk: 'USER_ID -> APP_USERS', desc: 'Authoritative judicial/statutory hold registry preventing erasure (6 rows: 2 active, 4 released in baseline).' },
    { name: 'DELETION_REQUESTS', pk: 'REQUEST_ID', fk: 'USER_ID -> APP_USERS', desc: 'Master consumer deletion requests submitted under GDPR Art. 17 (2 rows: Req #1 in PROCESSING, Req #23 in PENDING).' },
    { name: 'DELETION_REQUEST_ITEMS', pk: 'REQUEST_ITEM_ID', fk: 'REQUEST_ID -> DELETION_REQUESTS', desc: 'Granular line-item compliance decisions snapshotted from USER_DATA (9 items total; Req #1 has 3 approved, 3 retained).' },
    { name: 'AUDIT_LOGS', pk: 'LOG_ID', fk: 'REQUEST_ID -> DELETION_REQUESTS', desc: 'Append-only immutable compliance journal (40 baseline / 42 verified, protected by TRG_AUDIT_LOGS_IMMUTABLE).' }
  ];

  tables.forEach((t, idx) => {
    const col = idx % 2;
    const row = Math.floor(idx / 2);
    const x = 0.8 + col * 4.32;
    const y = 1.48 + row * 0.90;
    const w = 4.12;
    const h = 0.80;

    addCard(s, x, y, w, h, C.CARD_BG, C.BORDER);

    s.addShape(pres.ShapeType.roundRect, {
      x: x + 0.12, y: y + 0.10, w: 1.85, h: 0.22,
      fill: { color: C.INDIGO_LIGHT }, line: { color: C.INDIGO_BORDER, width: 1 }
    });
    s.addText(t.name, {
      x: x + 0.12, y: y + 0.10, w: 1.85, h: 0.22,
      fontFace: FONT_TITLE, fontSize: 8, bold: true, color: C.INDIGO,
      align: 'center', valign: 'middle'
    });

    s.addText(`PK: ${t.pk} | FK: ${t.fk}`, {
      x: x + 2.05, y: y + 0.10, w: 1.95, h: 0.22,
      fontFace: FONT_BODY, fontSize: 6.5, color: C.TEXT_LIGHT, valign: 'middle'
    });

    s.addText(t.desc, {
      x: x + 0.12, y: y + 0.36, w: 3.88, h: 0.38,
      fontFace: FONT_BODY, fontSize: 7.5, color: C.TEXT_MUTED
    });
  });
}

// ==========================================
// SLIDE 8: CONSTRAINTS & FINITE STATE MACHINES
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Data Integrity & State Machines',
    'Relational Constraints & Dual State Machines',
    'Enforcing ACID compliance and deterministic state transitions at the database layer');
  addFooter(s, 8);

  addCard(s, 0.8, 1.48, 4.05, 3.60, C.CARD_BG, C.BORDER);
  s.addShape(pres.ShapeType.roundRect, {
    x: 0.95, y: 1.62, w: 2.2, h: 0.24,
    fill: { color: C.PURPLE_LIGHT }, line: { color: C.PURPLE_BORDER, width: 1 }
  });
  s.addText('INTEGRITY & TRIGGER RULES', {
    x: 0.95, y: 1.62, w: 2.2, h: 0.24,
    fontFace: FONT_BODY, fontSize: 7, bold: true, color: C.PURPLE,
    align: 'center', valign: 'middle'
  });

  s.addText('Database-Level Constraints', {
    x: 0.95, y: 1.95, w: 3.75, h: 0.30,
    fontFace: FONT_TITLE, fontSize: 11.5, bold: true, color: C.TEXT_MAIN
  });

  const integrityRules = [
    'Primary & Foreign Key Constraints: Cascade-safe relationships preventing orphan deletion requests or item records.',
    'Check Constraints: Enforce strict enum values for request statuses (PENDING, PROCESSING, COMPLETED, REJECTED) and item statuses (PENDING, APPROVED, RETAINED, PURGED).',
    'Anti-Tamper Immutability Trigger (TRG_AUDIT_LOGS_IMMUTABLE): Database trigger intercepts UPDATE or DELETE attempts on AUDIT_LOGS, immediately raising ORA-20050.',
    'Automatic Policy Triggers: TRG_RETENTION_RULES_AUDIT and TRG_LEGAL_HOLDS_AUDIT record policy changes into AUDIT_LOGS.',
    'Schema Boundary Guarantee: Legacy production schema CP_PROJECT is strictly isolated and 100% untouched (7 tables, 102 rows, 49 objects).'
  ];

  const ruleBullets = integrityRules.map(r => ({
    text: r + '\n',
    options: { bullet: true, fontFace: FONT_BODY, fontSize: 7.8, color: C.TEXT_MUTED, lineSpacing: 14 }
  }));
  s.addText(ruleBullets, {
    x: 0.95, y: 2.30, w: 3.75, h: 2.65, valign: 'top'
  });

  addCard(s, 5.15, 1.48, 4.05, 3.60, C.CARD_BG, C.BORDER);
  s.addShape(pres.ShapeType.roundRect, {
    x: 5.30, y: 1.62, w: 2.2, h: 0.24,
    fill: { color: C.GREEN_LIGHT }, line: { color: C.GREEN_BORDER, width: 1 }
  });
  s.addText('DUAL STATE MACHINE LIFECYCLE', {
    x: 5.30, y: 1.62, w: 2.2, h: 0.24,
    fontFace: FONT_BODY, fontSize: 7, bold: true, color: C.GREEN,
    align: 'center', valign: 'middle'
  });

  s.addText('Deterministic State Transitions', {
    x: 5.30, y: 1.95, w: 3.75, h: 0.30,
    fontFace: FONT_TITLE, fontSize: 11.5, bold: true, color: C.TEXT_MAIN
  });

  s.addText('1. Master Deletion Request Lifecycle:', {
    x: 5.30, y: 2.30, w: 3.75, h: 0.24,
    fontFace: FONT_TITLE, fontSize: 8.5, bold: true, color: C.INDIGO
  });

  s.addShape(pres.ShapeType.rect, {
    x: 5.30, y: 2.58, w: 3.75, h: 0.50,
    fill: { color: C.BG }, line: { color: C.BORDER, width: 1 }
  });
  s.addText('PENDING  -->  PROCESSING  -->  COMPLETED\n                           └─► REJECTED', {
    x: 5.35, y: 2.62, w: 3.65, h: 0.42,
    fontFace: 'Consolas', fontSize: 8, color: C.TEXT_MAIN, align: 'center', valign: 'middle'
  });

  s.addText('2. Granular Item Decision Lifecycle:', {
    x: 5.30, y: 3.20, w: 3.75, h: 0.24,
    fontFace: FONT_TITLE, fontSize: 8.5, bold: true, color: C.PURPLE
  });

  s.addShape(pres.ShapeType.rect, {
    x: 5.30, y: 3.48, w: 3.75, h: 1.45,
    fill: { color: C.BG }, line: { color: C.BORDER, width: 1 }
  });
  s.addText('PENDING (Initial Snapshot)\n  ├─► APPROVED (Retention Expired & No Legal Hold)\n  │     └─► PURGED ([PURGED_RTBF_VERIFIED], IS_PURGED=1)\n  └─► RETAINED (Active Legal Hold or Statutory Window Active)\n\n* Ground Truth: Request #1 remains in PROCESSING status\n  (3 items APPROVED, 3 items RETAINED; zero soft-purges completed).', {
    x: 5.35, y: 3.52, w: 3.65, h: 1.35,
    fontFace: 'Consolas', fontSize: 7.2, color: C.TEXT_MAIN, valign: 'top'
  });
}

// ==========================================
// SLIDE 9: AUTHORITATIVE PL/SQL ENGINE
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Stored Logic & Database Kernel',
    'Authoritative PL/SQL Engine: Packages, Triggers & Views',
    'Database-native compliance procedures, triggers, and reporting views');
  addFooter(s, 9);

  const plsqlBlocks = [
    {
      pkg: 'PKG_COMPLIANCE_ENGINE',
      title: 'Compliance Evaluation & Processing',
      color: C.INDIGO, bg: C.INDIGO_LIGHT, border: C.INDIGO_BORDER,
      bullets: [
        'SUBMIT_REQUEST(p_user_id, p_reason, p_request_id): Validates active user, checks duplicate requests, and snapshots active user data items.',
        'EVALUATE_ITEMS(p_request_id, p_reviewer_id): Evaluates each item against active legal holds and statutory retention rules; sets APPROVED or RETAINED.',
        'EXECUTE_PROCESSING(p_request_id, p_operator_id, p_dry_run): Two-stage processor. When p_dry_run=\'TRUE\', simulates without altering rows. When \'FALSE\', updates DATA_VALUE to [PURGED_RTBF_VERIFIED].',
        'Helper Functions: IS_ITEM_ON_HOLD and IS_RETENTION_EXPIRED evaluate hold hierarchy and category retention windows.'
      ]
    },
    {
      pkg: 'PKG_RULE_MANAGER & PKG_AUDIT',
      title: 'Policy Governance & Audit Trail',
      color: C.PURPLE, bg: C.PURPLE_LIGHT, border: C.PURPLE_BORDER,
      bullets: [
        'PKG_RULE_MANAGER.SET_RETENTION_RULE: Upserts category retention durations with admin validation.',
        'PKG_RULE_MANAGER.CREATE_LEGAL_HOLD: Enacts judicial freezes across USER_LEVEL, CATEGORY_LEVEL, or ITEM_SPECIFIC scope.',
        'PKG_RULE_MANAGER.RELEASE_LEGAL_HOLD: Releases hold with required audit explanation.',
        'PKG_AUDIT.LOG_EVENT: Centralized audit logging helper inserting into AUDIT_LOGS within caller transaction boundary (audit failures bubble up).',
        'TRG_AUDIT_LOGS_IMMUTABLE: Trigger intercepts UPDATE/DELETE on AUDIT_LOGS and raises ORA-20050.'
      ]
    },
    {
      pkg: '6 REPORTING VIEWS',
      title: 'Real-Time Compliance Reporting',
      color: C.GREEN, bg: C.GREEN_LIGHT, border: C.GREEN_BORDER,
      bullets: [
        'VW_COMPLIANCE_AUDIT_TRAIL: Resolves user IDs to actor and affected names and roles for audit review.',
        'VW_DELETION_REQUEST_SUMMARY: Aggregates counts of approved, retained, purged, and pending items per request.',
        'VW_ITEM_DECISION_REPORT: Detailed item-level compliance report presenting statutory reasons.',
        'VW_LEGAL_HOLDS_ACTIVE: Overview of active legal holds that override erasure requests.',
        'VW_USER_DATA_SUMMARY: Overview of personal data volume and purge status per category.',
        'VW_ACTIVE_RETENTION_POLICIES: Transparency feed of retention schedules and legal bases.'
      ]
    }
  ];

  plsqlBlocks.forEach((b, idx) => {
    const x = 0.8 + idx * 2.88;
    addCard(s, x, 1.48, 2.70, 3.60, C.CARD_BG, b.border);

    s.addShape(pres.ShapeType.roundRect, {
      x: x + 0.15, y: 1.62, w: 2.2, h: 0.24,
      fill: { color: b.bg }, line: { color: b.border, width: 1 }
    });
    s.addText(b.pkg, {
      x: x + 0.15, y: 1.62, w: 2.2, h: 0.24,
      fontFace: 'Consolas', fontSize: 7, bold: true, color: b.color,
      align: 'center', valign: 'middle'
    });

    s.addText(b.title, {
      x: x + 0.15, y: 1.95, w: 2.40, h: 0.40,
      fontFace: FONT_TITLE, fontSize: 10.5, bold: true, color: C.TEXT_MAIN
    });

    const textItems = b.bullets.map(it => ({
      text: it + '\n',
      options: { bullet: true, fontFace: FONT_BODY, fontSize: 7.6, color: C.TEXT_MUTED, lineSpacing: 13 }
    }));
    s.addText(textItems, {
      x: x + 0.15, y: 2.40, w: 2.40, h: 2.55, valign: 'top'
    });
  });
}

// ==========================================
// SLIDE 10: JAVA BACKEND & REST API (25 Total Routes)
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Backend Services & REST API',
    'Java Backend Architecture: 18 Canonical Endpoints (25 Total Handled)',
    'Lightweight zero-framework HTTP server with Data Access Object (DAO) architecture and Anti-IDOR security');
  addFooter(s, 10);

  addCard(s, 0.8, 1.48, 3.30, 3.60, C.CARD_BG, C.BORDER);
  s.addShape(pres.ShapeType.roundRect, {
    x: 0.95, y: 1.62, w: 1.8, h: 0.24,
    fill: { color: C.INDIGO_LIGHT }, line: { color: C.INDIGO_BORDER, width: 1 }
  });
  s.addText('CORE ARCHITECTURE', {
    x: 0.95, y: 1.62, w: 1.8, h: 0.24,
    fontFace: FONT_BODY, fontSize: 7, bold: true, color: C.INDIGO,
    align: 'center', valign: 'middle'
  });

  s.addText('Zero-Framework Java 11', {
    x: 0.95, y: 1.95, w: 3.00, h: 0.30,
    fontFace: FONT_TITLE, fontSize: 11, bold: true, color: C.TEXT_MAIN
  });

  const archBullets = [
    'Pure Java 11 com.sun.net.httpserver.HttpServer on port 8080 (zero Spring or external servlet containers).',
    'Data Access Object (DAO) Pattern: UserDao, UserPortalDao, AdminPortalDao with PreparedStatement bind variables.',
    'ConnectionFactory: Manages Oracle JDBC (ojdbc11.jar) connections via DriverManager with 3s login timeout and try-with-resources leak prevention.',
    'SessionManager: Issues and validates 64-character hex Bearer tokens with in-memory TTL session invalidation.',
    'Anti-IDOR Protection: /api/user/* endpoints derive userId strictly from session token, preventing cross-user data access.',
    'Lightweight JSON: Custom SimpleJsonParser & JsonUtil eliminating third-party parser vulnerabilities.'
  ];
  const bList = archBullets.map(b => ({
    text: b + '\n',
    options: { bullet: true, fontFace: FONT_BODY, fontSize: 7.6, color: C.TEXT_MUTED, lineSpacing: 13 }
  }));
  s.addText(bList, {
    x: 0.95, y: 2.30, w: 3.00, h: 2.65, valign: 'top'
  });

  addCard(s, 4.30, 1.48, 4.90, 3.60, C.CARD_BG, C.BORDER);
  s.addShape(pres.ShapeType.roundRect, {
    x: 4.45, y: 1.62, w: 3.3, h: 0.24,
    fill: { color: C.GREEN_LIGHT }, line: { color: C.GREEN_BORDER, width: 1 }
  });
  s.addText('18 CANONICAL ROUTES + 7 ALIASES (25 TOTAL)', {
    x: 4.45, y: 1.62, w: 3.3, h: 0.24,
    fontFace: FONT_BODY, fontSize: 6.8, bold: true, color: C.GREEN,
    align: 'center', valign: 'middle'
  });

  s.addText('Complete API Inventory (Reconciled & Tested)', {
    x: 4.45, y: 1.95, w: 4.50, h: 0.30,
    fontFace: FONT_TITLE, fontSize: 11, bold: true, color: C.TEXT_MAIN
  });

  const apis = [
    { cat: 'System & Auth (4 Routes: 4 Canonical)', eps: 'GET /api/health (SELECT 1 FROM DUAL)\nPOST /api/auth/login  |  POST /api/auth/logout  |  GET /api/auth/me' },
    { cat: 'User Privacy Portal (8 Routes: 5 Canonical + 3 Aliases)', eps: 'GET /api/user/dashboard  |  GET /api/user/data (alias: /api/users/{id}/data)\nPOST /api/user/requests (alias: /api/requests)\nGET /api/user/requests (alias: /api/users/{id}/requests)  |  GET /api/user/requests/{id}\nGET /api/user/retention-info' },
    { cat: 'Admin Governance (13 Routes: 9 Canonical + 4 Aliases)', eps: 'GET /api/admin/dashboard (alias: /api/dashboard/kpis)  |  GET /api/admin/users (with /{id})\nGET /api/admin/user-data  |  GET /api/admin/requests (with /{id})\nPOST /api/admin/requests/{id}/evaluate  |  POST /api/admin/requests/{id}/process\nGET /api/admin/retention-rules (with PUT & alias /api/rules)\nGET /api/admin/legal-holds (with POST, /release & alias /api/holds)\nGET /api/admin/audit-logs (alias: /api/audit)' }
  ];

  apis.forEach((a, aIdx) => {
    const ay = 2.30 + aIdx * 0.88;
    s.addShape(pres.ShapeType.roundRect, {
      x: 4.45, y: ay, w: 4.60, h: 0.80,
      fill: { color: C.BG }, line: { color: C.BORDER, width: 1 }
    });
    s.addText(a.cat, {
      x: 4.55, y: ay + 0.05, w: 4.40, h: 0.18,
      fontFace: FONT_TITLE, fontSize: 7.8, bold: true, color: C.INDIGO
    });
    s.addText(a.eps, {
      x: 4.55, y: ay + 0.24, w: 4.40, h: 0.52,
      fontFace: 'Consolas', fontSize: 6.8, color: C.TEXT_MAIN
    });
  });
}

// ==========================================
// SLIDE 11: DUAL-PORTAL UI DESIGN (High-Res After Screenshots)
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'User Experience & Dual Portals',
    'Executive Light Porcelain Interface: End-User Portal & Admin Console',
    'Desktop-first, porcelain & indigo glassmorphic interfaces designed for transparency and operational control');
  addFooter(s, 11);

  // High-Resolution Screenshot Paths from assets/screenshots/after/
  const imgUserAfter = path.join(__dirname, '..', '..', 'assets', 'screenshots', 'after', 'user_portal_dash_1920x1080.png');
  const imgAdminAfter = path.join(__dirname, '..', '..', 'assets', 'screenshots', 'after', 'admin_dash_1920x1080.png');

  // Fallback paths if after/ is relocated
  const imgUser = fs.existsSync(imgUserAfter) ? imgUserAfter : path.join(__dirname, '..', '..', 'assets', 'screenshots', 'user_portal_1366x768.png');
  const imgAdmin = fs.existsSync(imgAdminAfter) ? imgAdminAfter : path.join(__dirname, '..', '..', 'assets', 'screenshots', 'admin_panel_1366x768.png');

  // Left Card: End-User Privacy Portal
  addCard(s, 0.8, 1.48, 4.10, 3.60, C.CARD_BG, C.BORDER);

  s.addShape(pres.ShapeType.roundRect, {
    x: 0.95, y: 1.60, w: 1.8, h: 0.22,
    fill: { color: C.INDIGO_LIGHT }, line: { color: C.INDIGO_BORDER, width: 1 }
  });
  s.addText('END-USER PRIVACY PORTAL', {
    x: 0.95, y: 1.60, w: 1.8, h: 0.22,
    fontFace: FONT_BODY, fontSize: 7, bold: true, color: C.INDIGO,
    align: 'center', valign: 'middle'
  });

  s.addText('user-portal/index.html (:3000) — Persona: Evan Mixed (User 5)', {
    x: 0.95, y: 1.85, w: 3.8, h: 0.22,
    fontFace: 'Consolas', fontSize: 7.5, color: C.TEXT_MUTED
  });

  if (fs.existsSync(imgUser)) {
    s.addImage({
      path: imgUser,
      x: 0.95, y: 2.10, w: 3.80, h: 2.10
    });
  }

  s.addText('Features: Persona Evan Mixed (User 5). Displays category footprint, countdown to retention expiry, active request tracking, and deletion submission modal.', {
    x: 0.95, y: 4.25, w: 3.80, h: 0.70,
    fontFace: FONT_BODY, fontSize: 7.5, color: C.TEXT_MUTED
  });

  // Right Card: Compliance Admin Console
  addCard(s, 5.10, 1.48, 4.10, 3.60, C.CARD_BG, C.BORDER);

  s.addShape(pres.ShapeType.roundRect, {
    x: 5.25, y: 1.60, w: 2.1, h: 0.22,
    fill: { color: C.PURPLE_LIGHT }, line: { color: C.PURPLE_BORDER, width: 1 }
  });
  s.addText('COMPLIANCE ADMIN CONSOLE', {
    x: 5.25, y: 1.60, w: 2.1, h: 0.22,
    fontFace: FONT_BODY, fontSize: 7, bold: true, color: C.PURPLE,
    align: 'center', valign: 'middle'
  });

  s.addText('admin-panel/index.html (:3000) — Persona: Marcus Vance (Admin 9)', {
    x: 5.25, y: 1.85, w: 3.8, h: 0.22,
    fontFace: 'Consolas', fontSize: 7.5, color: C.TEXT_MUTED
  });

  if (fs.existsSync(imgAdmin)) {
    s.addImage({
      path: imgAdmin,
      x: 5.25, y: 2.10, w: 3.80, h: 2.10
    });
  }

  s.addText('Features: Persona Marcus Vance (Admin 9). 5 executive KPI cards, item review matrix, "Evaluate Policy" trigger, dry-run simulation box, and immutable audit log viewer.', {
    x: 5.25, y: 4.25, w: 3.80, h: 0.70,
    fontFace: FONT_BODY, fontSize: 7.5, color: C.TEXT_MUTED
  });
}

// ==========================================
// SLIDE 12: END-TO-END WORKFLOW LIFECYCLE
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Lifecycle Execution Workflow',
    'End-to-End Right-to-Erasure Workflow: 6-Stage Pipeline',
    'Deterministic pipeline from user submission to dry-run simulation, soft-purge, and audit logging');
  addFooter(s, 12);

  const steps = [
    {
      step: '01', title: 'Request Submission',
      role: 'DATA SUBJECT', roleBg: C.INDIGO_LIGHT, roleColor: C.INDIGO,
      desc: 'Consumer submits deletion request via POST /api/user/requests -> PKG_COMPLIANCE_ENGINE.SUBMIT_REQUEST creates master record in DELETION_REQUESTS (PENDING).'
    },
    {
      step: '02', title: 'Data Snapshotting',
      role: 'DATABASE KERNEL', roleBg: C.BG, roleColor: C.TEXT_MUTED,
      desc: 'Procedure loops through user personal data records in USER_DATA and snapshots line items into DELETION_REQUEST_ITEMS in PENDING status.'
    },
    {
      step: '03', title: 'Policy Evaluation',
      role: 'COMPLIANCE OFFICER', roleBg: C.PURPLE_LIGHT, roleColor: C.PURPLE,
      desc: 'Admin triggers POST /api/admin/requests/{id}/evaluate -> PKG_COMPLIANCE_ENGINE.EVALUATE_ITEMS cross-checks LEGAL_HOLDS & RETENTION_RULES; marks APPROVED or RETAINED.'
    },
    {
      step: '04', title: 'Dry-Run Simulation',
      role: 'SAFETY REVIEW', roleBg: C.AMBER_LIGHT, roleColor: C.AMBER,
      desc: 'Operator triggers POST /api/admin/requests/{id}/process with dryRun=true -> Simulates purge impact; reports counts with zero database mutations.'
    },
    {
      step: '05', title: 'Live Soft-Purge',
      role: 'CONFIRMED PURGE', roleBg: C.GREEN_LIGHT, roleColor: C.GREEN,
      desc: 'Operator confirms live execution with dryRun=false -> Updates DATA_VALUE to [PURGED_RTBF_VERIFIED], IS_PURGED=1. Foreign keys and row structure preserved.'
    },
    {
      step: '06', title: 'Audit & Finalization',
      role: 'AUDIT LOGGING', roleBg: C.RED_LIGHT, roleColor: C.RED,
      desc: 'Master request marked COMPLETED; subject account DEACTIVATED; PKG_AUDIT logs immutable audit entry into AUDIT_LOGS.'
    }
  ];

  steps.forEach((st, idx) => {
    const col = idx % 3;
    const row = Math.floor(idx / 3);
    const x = 0.8 + col * 2.88;
    const y = 1.48 + row * 1.82;
    const w = 2.70;
    const h = 1.68;

    addCard(s, x, y, w, h, C.CARD_BG, C.BORDER);

    s.addShape(pres.ShapeType.roundRect, {
      x: x + 0.12, y: y + 0.12, w: 0.35, h: 0.24,
      fill: { color: C.INDIGO }
    });
    s.addText(st.step, {
      x: x + 0.12, y: y + 0.12, w: 0.35, h: 0.24,
      fontFace: FONT_TITLE, fontSize: 8.5, bold: true, color: C.TEXT_WHITE,
      align: 'center', valign: 'middle'
    });

    s.addShape(pres.ShapeType.roundRect, {
      x: x + 0.52, y: y + 0.12, w: 1.5, h: 0.24,
      fill: { color: st.roleBg }, line: { color: C.BORDER, width: 1 }
    });
    s.addText(st.role, {
      x: x + 0.52, y: y + 0.12, w: 1.5, h: 0.24,
      fontFace: FONT_BODY, fontSize: 6.5, bold: true, color: st.roleColor,
      align: 'center', valign: 'middle'
    });

    s.addText(st.title, {
      x: x + 0.12, y: y + 0.42, w: 2.45, h: 0.28,
      fontFace: FONT_TITLE, fontSize: 10.5, bold: true, color: C.TEXT_MAIN
    });

    s.addText(st.desc, {
      x: x + 0.12, y: y + 0.72, w: 2.45, h: 0.85,
      fontFace: FONT_BODY, fontSize: 7.6, color: C.TEXT_MUTED
    });
  });
}

// ==========================================
// SLIDE 13: EMPIRICAL VERIFICATION & TEST EVIDENCE (439 Tests)
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Empirical Verification & Test Results',
    'System Verification, Test Evidence & Live Renders',
    '100% test pass rate across separate backend, frontend, and smoke test suites (439 total tests)');
  addFooter(s, 13);

  const metrics = [
    { num: '439 Tests', label: 'TOTAL TEST SUITES', desc: '100% Pass Rate across all project verification suites' },
    { num: '371 Backend', label: 'OFFLINE & CORE TESTS', desc: '195 Core Assertions (4 suites) + 176 Regression Tests' },
    { num: '68 Assertions', label: 'FRONTEND INTEGRATION', desc: '17 Real Browser Scenarios + 5 Pre-flight Probes' },
    { num: 'Table Invariance', label: 'ROW-COUNT VERIFIED', desc: 'USER_DATA (18 rows, 0 purged), CP_PROJECT (102 rows)' }
  ];

  metrics.forEach((m, mIdx) => {
    const x = 0.8 + mIdx * 2.16;
    addCard(s, x, 1.48, 2.05, 0.95, C.CARD_BG, C.BORDER);
    s.addText(m.num, {
      x: x + 0.1, y: 1.55, w: 1.85, h: 0.35,
      fontFace: FONT_TITLE, fontSize: 12.5, bold: true, color: C.INDIGO
    });
    s.addText(m.label, {
      x: x + 0.1, y: 1.90, w: 1.85, h: 0.20,
      fontFace: FONT_BODY, fontSize: 7, bold: true, color: C.TEXT_MAIN
    });
    s.addText(m.desc, {
      x: x + 0.1, y: 2.10, w: 1.85, h: 0.25,
      fontFace: FONT_BODY, fontSize: 6.5, color: C.TEXT_MUTED
    });
  });

  addCard(s, 0.8, 2.55, 4.30, 2.55, C.CARD_BG, C.BORDER);
  s.addText('Distinct Verification Suites & Baseline State', {
    x: 0.95, y: 2.65, w: 4.0, h: 0.25,
    fontFace: FONT_TITLE, fontSize: 10, bold: true, color: C.TEXT_MAIN
  });

  const testLines = [
    'Backend Integration (195 Assertions Passed across 4 Suites): LiveBusinessApiTest (54/54), UserPortalIntegrationTest (48/48), AuthFoundationTest (66/66), BackendFoundationTest (27/27) + LiveJdbcTest probe.',
    'Frontend Integration (68 Assertions Passed across 17 Scenarios): Verified auth contract, deletion submission, multi-gate evaluation, dry-run simulation, and live audit logging.',
    'Task 6 Smoke Test (39 Checks Passed): Validated clean startup orchestration, consumer portal workflows, admin studio review, and visual evidence presence.',
    'Table Row-Count Preservation: Pre- and post-test audits verified table row counts: APP_USERS=10, DATA_CATEGORIES=9, USER_DATA=18 (0 soft-purged), RETENTION_RULES=9, LEGAL_HOLDS=6, REQUESTS=2, ITEMS=9, AUDIT_LOGS=40/42.',
    'Historical CP_PROJECT Schema: 100% untouched (7 tables, 102 rows, 49 objects).'
  ];
  const tBullets = testLines.map(t => ({
    text: t + '\n',
    options: { bullet: true, fontFace: FONT_BODY, fontSize: 7.2, color: C.TEXT_MUTED, lineSpacing: 12.5 }
  }));
  s.addText(tBullets, {
    x: 0.95, y: 2.95, w: 4.0, h: 2.05, valign: 'top'
  });

  const imgHubAfter = path.join(__dirname, '..', '..', 'assets', 'screenshots', 'after', 'hub_1920x1080.png');
  const imgHub = fs.existsSync(imgHubAfter) ? imgHubAfter : path.join(__dirname, '..', '..', 'assets', 'screenshots', 'hub_1366x768.png');

  addCard(s, 5.25, 2.55, 3.95, 2.55, C.CARD_BG, C.BORDER);
  s.addText('Live Application Hub (Executive Light Porcelain)', {
    x: 5.40, y: 2.65, w: 3.65, h: 0.25,
    fontFace: FONT_TITLE, fontSize: 10, bold: true, color: C.TEXT_MAIN
  });

  if (fs.existsSync(imgHub)) {
    s.addImage({
      path: imgHub,
      x: 5.40, y: 2.95, w: 3.65, h: 2.00
    });
  }
}

// ==========================================
// SLIDE 14: LIMITATIONS, FUTURE SCOPE & CONCLUSION
// ==========================================
{
  const s = pres.addSlide();
  s.background = { color: C.BG };
  addHeader(s, 'Limitations, Future Scope & Conclusion',
    'Academic Limitations, Future Scope & Conclusion',
    'Engineering significance, research boundaries, and pathways for enterprise scaling');
  addFooter(s, 14);

  const sections = [
    {
      title: 'Academic Limitations',
      tag: 'RESEARCH BOUNDARIES',
      tagBg: C.AMBER_LIGHT, tagColor: C.AMBER, border: C.AMBER_BORDER,
      points: [
        'Educational Reference Implementation: Models the technical mechanisms of GDPR Art. 17; not an accredited legal advisory tool.',
        'Single-PDB Architecture: Validated on Oracle AI Database 26ai Free single pluggable database (FREEPDB1); distributed 2PC not evaluated.',
        'Soft-Purge Scope: Focuses on field-level redaction ([PURGED_RTBF_VERIFIED]) to preserve relational integrity rather than physical disk block overwriting.'
      ]
    },
    {
      title: 'Future Scope & Scaling',
      tag: 'PROPOSED ENHANCEMENTS',
      tagBg: C.INDIGO_LIGHT, tagColor: C.INDIGO, border: C.INDIGO_BORDER,
      points: [
        'Connection Pooling: Integrating pooled connection libraries (e.g. HikariCP or Oracle UCP) to scale concurrent throughput beyond direct DriverManager connections.',
        'Multi-Tenant Sharding: Dynamic tenant isolation across distributed enterprise database clusters with automated policy replication.',
        'Unstructured Data Discovery: Connectors scanning object storage buckets (AWS S3, OCI) for unindexed PII.',
        'Cryptographic Receipts & ZK-Proofs: Issuing cryptographic compliance certificates and zero-knowledge proofs for third-party auditing.'
      ]
    },
    {
      title: 'Project Conclusion',
      tag: 'ENGINEERING SUMMARY',
      tagBg: C.GREEN_LIGHT, tagColor: C.GREEN, border: C.GREEN_BORDER,
      points: [
        'Successfully reconciled the industrial tension between privacy rights and statutory data retention.',
        'Demonstrated that embedding compliance logic in the Oracle PL/SQL kernel provides superior security and ACID consistency.',
        'Delivered a verified, zero-framework, multi-tier capstone solution validated by separate backend, frontend, and smoke test suites.'
      ]
    }
  ];

  sections.forEach((sec, idx) => {
    const x = 0.8 + idx * 2.88;
    addCard(s, x, 1.48, 2.70, 3.60, C.CARD_BG, sec.border);

    s.addShape(pres.ShapeType.roundRect, {
      x: x + 0.15, y: 1.62, w: 1.6, h: 0.24,
      fill: { color: sec.tagBg }, line: { color: sec.border, width: 1 }
    });
    s.addText(sec.tag, {
      x: x + 0.15, y: 1.62, w: 1.6, h: 0.24,
      fontFace: FONT_BODY, fontSize: 7, bold: true, color: sec.tagColor,
      align: 'center', valign: 'middle'
    });

    s.addText(sec.title, {
      x: x + 0.15, y: 1.95, w: 2.40, h: 0.35,
      fontFace: FONT_TITLE, fontSize: 11, bold: true, color: C.TEXT_MAIN
    });

    const textItems = sec.points.map(pt => ({
      text: pt + '\n',
      options: { bullet: true, fontFace: FONT_BODY, fontSize: 7.8, color: C.TEXT_MUTED, lineSpacing: 14 }
    }));
    s.addText(textItems, {
      x: x + 0.15, y: 2.35, w: 2.40, h: 2.60, valign: 'top'
    });
  });
}

// Helper to generate synchronized PDF export
function generatePdfExport() {
  const { execSync } = require('child_process');
  const projectRoot = path.join(__dirname, '..', '..');
  const outputPdfPath = path.join(__dirname, 'AURORA_LEDGER_Final_Presentation.pdf');
  const chromePath = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';
  
  if (!fs.existsSync(chromePath)) {
    console.log('[Notice] Chrome not detected at default path; skipping PDF export.');
    return;
  }

  const scratchDir = path.join(process.env.USERPROFILE || 'C:\\Users\\LENOVO', '.gemini', 'antigravity', 'brain', '8966d119-d3ae-4707-8e4d-5e1a4cb94572', 'scratch');
  const renderScriptPath = path.join(scratchDir, 'render_pdf.js');
  if (fs.existsSync(renderScriptPath)) {
    console.log('Rendering synchronized PDF export...');
    try {
      execSync(`node "${renderScriptPath}"`, { stdio: 'inherit' });
    } catch (e) {
      console.warn('PDF export generation encountered a non-fatal error:', e.message);
    }
  }
}

// Write the updated presentation file
const outputPath = path.join(__dirname, 'AURORA_LEDGER_Final_Presentation.pptx');

console.log(`Writing reconciled presentation to: ${outputPath}...`);
pres.writeFile({ fileName: outputPath })
  .then(() => {
    console.log(`SUCCESS: Created presentation at ${outputPath}`);
    const stats = fs.statSync(outputPath);
    console.log(`File size: ${(stats.size / 1024).toFixed(1)} KB`);
    generatePdfExport();
  })
  .catch(err => {
    console.error(`ERROR generating presentation:`, err);
    process.exit(1);
  });
