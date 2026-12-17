/**
 * Sentrix — Security, Precision and Intelligence
 * Autonomous Beldex Rate & Nexus Selling Engine (INR Primary + Admin Access Control)
 */

// State
let ws = null;
let priceChart = null;
let currentCurrency = 'INR'; // Locked & defaulted to INR (₹)
let activeTimeframe = 1; // hours
let audioAlertEnabled = true;
let chartHistoryData = [];
let latestAnalysis = null;
let liveUsdInr = 92.90; // Updated dynamically from live FX & CoinGecko feeds
let latestNexusState = {
  rate_usd: null,
  rate_inr: null,
  status: 'awaiting_sync',
  status_detail: 'Ready for connection or Companion sync',
  last_sync_timestamp: 0,
  sync_method: 'none',
  premium_pct_vs_market: null
};
let audioContext = null;

// Admin Authentication State
let adminToken = localStorage.getItem('beldex_admin_token') || null;
let adminUsername = localStorage.getItem('beldex_admin_username') || null;
let isAdmin = false;

// SHA-256 credential digests ("username:password") for static GitHub Pages validation
const STATIC_ADMIN_DIGESTS = {
  admin: 'f1dcc366fa2f1649b271bdb7a50d12bda5145f51973234839c6ac1c9dc894246',
  Harish: '877a5fc34a46378d2f090c528f70e91d9ad8c8e68957974fc946750f9914d742',
  Karthik: 'a0fcbcaefda543c1400e578c272c5c0fc0ac3f2575f0b94bd0be175ccdb0256b',
  Yogesh: '1fe39fa051367127eae75c5b4b30fbdf74afac0d4d7c3624760dcf27f8649a3e',
};

async function computeSha256Hex(raw) {
  if (window.crypto && window.crypto.subtle) {
    const bytes = new TextEncoder().encode(raw);
    const hashBuf = await window.crypto.subtle.digest('SHA-256', bytes);
    return Array.from(new Uint8Array(hashBuf)).map(b => b.toString(16).padStart(2, '0')).join('');
  }
  // Compact pure-JS SHA-256 fallback when accessed over non-localhost HTTP
  const K = [
    0x428a2f98,0x71374491,0xb5c0fbcf,0xe9b5dba5,0x3956c25b,0x59f111f1,0x923f82a4,0xab1c5ed5,
    0xd807aa98,0x12835b01,0x243185be,0x550c7dc3,0x72be5d74,0x80deb1fe,0x9bdc06a7,0xc19bf174,
    0xe49b69c1,0xefbe4786,0x0fc19dc6,0x240ca1cc,0x2de92c6f,0x4a7484aa,0x5cb0a9dc,0x76f988da,
    0x983e5152,0xa831c66d,0xb00327c8,0xbf597fc7,0xc6e00bf3,0xd5a79147,0x06ca6351,0x14292967,
    0x27b70a85,0x2e1b2138,0x4d2c6dfc,0x53380d13,0x650a7354,0x766a0abb,0x81c2c92e,0x92722c85,
    0xa2bfe8a1,0xa81a664b,0xc24b8b70,0xc76c51a3,0xd192e819,0xd6990624,0xf40e3585,0x106aa070,
    0x19a4c116,0x1e376c08,0x2748774c,0x34b0bcb5,0x391c0cb3,0x4ed8aa4a,0x5b9cca4f,0x682e6ff3,
    0x748f82ee,0x78a5636f,0x84c87814,0x8cc70208,0x90befffa,0xa4506ceb,0xbef9a3f7,0xc67178f2
  ];
  const rotr = (n, x) => (x >>> n) | (x << (32 - n));
  const msg = unescape(encodeURIComponent(raw));
  const words = [];
  for (let i = 0; i < msg.length; i++) words[i >> 2] |= (msg.charCodeAt(i) & 0xff) << (24 - (i % 4) * 8);
  const bitLen = msg.length * 8;
  words[bitLen >> 5] |= 0x80 << (24 - (bitLen % 32));
  words[(((bitLen + 64) >> 9) << 4) + 15] = bitLen;
  let H = [0x6a09e667,0xbb67ae85,0x3c6ef372,0xa54ff53a,0x510e527f,0x9b05688c,0x1f83d9ab,0x5be0cd19];
  const w = new Array(64);
  for (let i = 0; i < words.length; i += 16) {
    let [a, b, c, d, e, f, g, h] = H;
    for (let t = 0; t < 64; t++) {
      if (t < 16) w[t] = words[i + t] | 0;
      else {
        const s0 = rotr(7, w[t - 15]) ^ rotr(18, w[t - 15]) ^ (w[t - 15] >>> 3);
        const s1 = rotr(17, w[t - 2]) ^ rotr(19, w[t - 2]) ^ (w[t - 2] >>> 10);
        w[t] = (w[t - 16] + s0 + w[t - 7] + s1) | 0;
      }
      const S1 = rotr(6, e) ^ rotr(11, e) ^ rotr(25, e);
      const ch = (e & f) ^ (~e & g);
      const t1 = (h + S1 + ch + K[t] + w[t]) | 0;
      const S0 = rotr(2, a) ^ rotr(13, a) ^ rotr(22, a);
      const maj = (a & b) ^ (a & c) ^ (b & c);
      const t2 = (S0 + maj) | 0;
      h = g; g = f; f = e; e = (d + t1) | 0; d = c; c = b; b = a; a = (t1 + t2) | 0;
    }
    H = [H[0]+a|0, H[1]+b|0, H[2]+c|0, H[3]+d|0, H[4]+e|0, H[5]+f|0, H[6]+g|0, H[7]+h|0];
  }
  return H.map(v => (v >>> 0).toString(16).padStart(8, '0')).join('');
}

async function verifyStaticAdminCredentials(user, pass) {
  const expected = STATIC_ADMIN_DIGESTS[user];
  if (!expected) return false;
  const actual = await computeSha256Hex(`${user}:${pass}`);
  return actual === expected;
}

// Detect static GitHub Pages environment
const isStaticHosted = window.location.hostname.includes('github.io') || 
                       window.location.protocol === 'file:' || 
                       !window.location.port;

let clientSettings = {
  surge_threshold_percent_30m: 3.0,
  cooldown_minutes: 30,
  target_sell_price_usd: 0.0,
  target_sell_price_inr: 7.50,
  user_holdings_bdx: 10000.0,
  telegram_enabled: false,
  telegram_bot_token: '',
  telegram_chat_id: '',
  email_enabled: true,
  email_to: 'nishanthvs23@gmail.com',
  smtp_host: 'smtp.gmail.com',
  smtp_port: 587,
  smtp_user: 'nishanthvs23@gmail.com',
  smtp_password: '',
  email_use_tls: true,
  sms_enabled: false,
  sms_to: '',
  sms_provider: 'twilio',
  discord_enabled: false,
  discord_webhook_url: '',
  last_alert_time: 0
};

// Initialize Web Audio Context for Chimes
function initAudio() {
  if (!audioContext) {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (AudioCtx) {
      audioContext = new AudioCtx();
    }
  }
}

// Play trading alert chime using Web Audio API
function playAlertChime() {
  if (!audioAlertEnabled) return;
  try {
    initAudio();
    if (!audioContext) return;
    if (audioContext.state === 'suspended') {
      audioContext.resume();
    }
    const now = audioContext.currentTime;

    // Dual-tone synthesizer alert
    const osc1 = audioContext.createOscillator();
    const osc2 = audioContext.createOscillator();
    const gainNode = audioContext.createGain();

    osc1.type = 'sine';
    osc1.frequency.setValueAtTime(587.33, now); // D5
    osc1.frequency.exponentialRampToValueAtTime(880.00, now + 0.15); // A5

    osc2.type = 'triangle';
    osc2.frequency.setValueAtTime(880.00, now + 0.15);
    osc2.frequency.exponentialRampToValueAtTime(1174.66, now + 0.35); // D6

    gainNode.gain.setValueAtTime(0.01, now);
    gainNode.gain.linearRampToValueAtTime(0.3, now + 0.05);
    gainNode.gain.exponentialRampToValueAtTime(0.001, now + 0.5);

    osc1.connect(gainNode);
    osc2.connect(gainNode);
    gainNode.connect(audioContext.destination);

    osc1.start(now);
    osc2.start(now + 0.15);
    osc1.stop(now + 0.2);
    osc2.stop(now + 0.5);
  } catch (e) {
    console.warn("Audio chime error:", e);
  }
}

// Toast Notification
function showToast(message, type = 'info') {
  const toast = document.createElement('div');
  const bg = type === 'success' ? 'bg-[#03c00b] text-[#040805] font-bold' : (type === 'error' ? 'bg-rose-600 text-white' : 'bg-[#00db09] text-[#040805] font-bold');
  toast.className = `fixed bottom-4 right-4 ${bg} px-4 py-3 rounded-lg shadow-xl text-xs font-semibold z-50 transition-all duration-300 transform translate-y-4 opacity-0`;
  toast.textContent = message;
  document.body.appendChild(toast);

  setTimeout(() => {
    toast.classList.remove('translate-y-4', 'opacity-0');
  }, 10);

  setTimeout(() => {
    toast.classList.add('translate-y-4', 'opacity-0');
    setTimeout(() => toast.remove(), 300);
  }, 3500);
}

// Format numbers
function formatPrice(val, decimals = 2) {
  if (val === null || val === undefined || isNaN(val)) return '--';
  return parseFloat(val).toFixed(decimals);
}

// Format time
function formatTime(epochSec) {
  if (!epochSec) return 'Never';
  const d = new Date(epochSec * 1000);
  return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
}

// --------------------------------------------------------------------------
// ADMIN AUTHENTICATION HELPERS
// --------------------------------------------------------------------------
function updateAdminUI() {
  const banner = document.getElementById('adminActiveBanner');
  const lockIcon = document.getElementById('adminLockIcon');
  const btnText = document.getElementById('adminBtnText');

  if (isAdmin) {
    if (banner) banner.classList.remove('hidden');
    if (lockIcon) lockIcon.textContent = "🔓";
    if (btnText) btnText.textContent = adminUsername ? `${adminUsername} (Lock)` : "Admin ON (Lock)";
  } else {
    if (banner) banner.classList.add('hidden');
    if (lockIcon) lockIcon.textContent = "🔒";
    if (btnText) btnText.textContent = "Admin";
  }
}

async function checkAdminSession() {
  if (!adminToken) {
    isAdmin = false;
    updateAdminUI();
    return;
  }

  if (isStaticHosted) {
    // In static mode, verify token presence
    isAdmin = true;
    updateAdminUI();
    return;
  }

  try {
    const res = await fetch('/api/auth/me', {
      headers: { 'Authorization': `Bearer ${adminToken}` }
    });
    if (res.ok) {
      const profile = await res.json();
      isAdmin = true;
      if (profile.username) {
        adminUsername = profile.username;
        try { localStorage.setItem('beldex_admin_username', adminUsername); } catch (e) {}
      }
    } else {
      isAdmin = false;
      adminUsername = null;
      adminToken = null;
      localStorage.removeItem('beldex_admin_token');
      localStorage.removeItem('beldex_admin_username');
    }
  } catch (e) {
    // Backend offline: keep existing session if present
    isAdmin = Boolean(adminToken);
  }
  updateAdminUI();
}

function promptAdminLogin(reason = "Access restricted to Administrator alone.") {
  showToast(`🔒 ${reason}`, "info");
  const modal = document.getElementById('adminLoginModal');
  if (modal) modal.classList.add('active');
}

// --------------------------------------------------------------------------
// UI UPDATERS (ALL INR PRIMARY)
// --------------------------------------------------------------------------
function updateHeroDisplay(analysis) {
  if (!analysis) return;
  latestAnalysis = analysis;

  const curInr = analysis.current_price_inr;
  const curUsd = analysis.current_price_usd;
  if (analysis.usd_inr_rate && analysis.usd_inr_rate > 50) {
    liveUsdInr = analysis.usd_inr_rate;
  } else if (curInr > 0 && curUsd > 0) {
    liveUsdInr = Number((curInr / curUsd).toFixed(2));
  }
  const fxElem = document.getElementById('liveFxRateDisplay');
  if (fxElem) fxElem.textContent = `FX: ₹${liveUsdInr.toFixed(2)}/$`;
  const basisElem = document.getElementById('marketBasisLabel');
  if (basisElem) {
    const indText = analysis.indian_exchange_inr ? ` • India Exch: ₹${analysis.indian_exchange_inr.toFixed(2)}` : '';
    basisElem.textContent = `KuCoin / CoinGecko${indText}`;
  }
  const pastInr = analysis.price_30m_inr;
  const pastUsd = analysis.price_30m_usd;
  const diffPct = analysis.diff_30m_pct;
  const diffInr = analysis.diff_30m_inr;
  const diffUsd = analysis.diff_30m_usd;

  // Primary rate in INR
  document.getElementById('heroCurInr').textContent = '₹' + formatPrice(curInr, 2);
  document.getElementById('heroCurUsd').textContent = `($${formatPrice(curUsd, 4)} USD)`;

  if (pastInr !== null && pastInr !== undefined) {
    document.getElementById('heroPastInr').textContent = '₹' + formatPrice(pastInr, 2);
    document.getElementById('heroPastUsd').textContent = `($${formatPrice(pastUsd, 4)} USD)`;
  }

  // 30m Diff formatting (INR PRIMARY)
  const diffInrElem = document.getElementById('diff30mInr');
  const diffPctElem = document.getElementById('diff30mPercent');
  const indElem = document.getElementById('diff30mIndicator');
  const diffUsdElem = document.getElementById('diff30mUsd');

  if (diffPct !== null && diffPct !== undefined) {
    const isPositive = diffPct >= 0;
    const sign = isPositive ? '+' : '-';
    
    diffInrElem.textContent = `${sign}₹${Math.abs(diffInr || 0).toFixed(2)}`;
    diffPctElem.textContent = `(${sign}${Math.abs(diffPct).toFixed(2)}%)`;
    diffPctElem.className = `text-[11px] font-bold font-mono ${isPositive ? 'rate-surge-positive' : 'rate-surge-negative'}`;

    indElem.innerHTML = isPositive
      ? '<i class="fa-solid fa-arrow-trend-up text-emerald-400"></i>'
      : '<i class="fa-solid fa-arrow-trend-down text-rose-400"></i>';

    diffUsdElem.textContent = `${sign}$${Math.abs(diffUsd || 0).toFixed(4)} USD`;

    // Signal banner
    const banner = document.getElementById('signalBanner');
    const signalTitle = document.getElementById('signalTitle');
    const signalDesc = document.getElementById('signalDesc');
    const glow = document.getElementById('ambientGlow');

    if (analysis.is_high_demand_surge || analysis.is_target_sell_reached) {
      playAlertChime();
      banner.className = "p-3.5 rounded-xl bg-[#00db09]/15 border border-[#00db09]/65 flex items-center justify-between gap-3 shadow-lg shadow-[#00db09]/15";
      signalTitle.className = "text-xs font-black text-emerald-300 uppercase tracking-wide";
      signalTitle.textContent = "🚨 " + (analysis.recommendation || "STRONG SELL OPPORTUNITY");
      signalDesc.textContent = (analysis.alert_reasons && analysis.alert_reasons.length) 
        ? analysis.alert_reasons.join(" • ") 
        : `30-Minute INR Surge +${diffPct.toFixed(2)}% detected!`;
      glow.className = "absolute -right-20 -top-20 w-80 h-80 rounded-full bg-emerald-500/30 blur-3xl pointer-events-none";
    } else {
      banner.className = "p-3.5 rounded-xl bg-[#0e1310] border border-[#00db09]/30 flex items-center justify-between gap-3";
      signalTitle.className = "text-xs font-bold text-emerald-400 uppercase tracking-wide";
      signalTitle.textContent = analysis.recommendation || "HOLD / MONITOR";
      signalDesc.textContent = `30m INR Diff is ${sign}₹${Math.abs(diffInr || 0).toFixed(2)} (${sign}${Math.abs(diffPct).toFixed(2)}%). Sentrix will alert you on high demand spikes.`;
      glow.className = "absolute -right-20 -top-20 w-80 h-80 rounded-full bg-emerald-500/10 blur-3xl pointer-events-none";
    }
  }

  // Portfolio in INR
  const holdings = analysis.holdings_bdx || clientSettings.user_holdings_bdx || 10000;
  const portInr = curInr * holdings;
  const portUsd = curUsd * holdings;

  document.getElementById('heroHoldingsAmount').textContent = `${holdings.toLocaleString()} BDX`;
  document.getElementById('heroPortInr').textContent = `₹${portInr.toLocaleString('en-IN', { maximumFractionDigits: 0 })}`;
  document.getElementById('heroPortUsd').textContent = `($${portUsd.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} USD)`;

  if (analysis.profit_gain_30m_inr !== null && analysis.profit_gain_30m_inr !== undefined) {
    const pSign = analysis.profit_gain_30m_inr >= 0 ? '+' : '';
    document.getElementById('heroPortGain').textContent = `${pSign}₹${Math.abs(analysis.profit_gain_30m_inr).toFixed(0)} in 30m`;
  }

  // Multi-Timeframe Matrix in INR
  updateMatrixCell('5m', analysis.diff_5m);
  updateMatrixCell('10m', analysis.diff_10m);
  updateMatrixCell('15m', analysis.diff_15m);
  updateMatrixCell('30m', { diff_pct: analysis.diff_30m_pct, diff_inr: analysis.diff_30m_inr });
  updateMatrixCell('1h', analysis.diff_1h);
  updateMatrixCell('24h', analysis.diff_24h);

  document.getElementById('lastTickTime').textContent = formatTime(analysis.timestamp);
  updateSellingLadder(curInr, curUsd);
  updateNexusMenuUI();
}

function updateMatrixCell(windowKey, diffObj) {
  const inrElem = document.getElementById(`matrix${windowKey}Inr`);
  const pctElem = document.getElementById(`matrix${windowKey}Pct`);
  if (!inrElem || !pctElem) return;

  if (diffObj && diffObj.diff_pct !== null && diffObj.diff_pct !== undefined) {
    const isPos = diffObj.diff_pct >= 0;
    const sign = isPos ? '+' : '-';
    const diffInrVal = diffObj.diff_inr !== undefined && diffObj.diff_inr !== null 
      ? Math.abs(diffObj.diff_inr).toFixed(2)
      : (Math.abs(diffObj.diff_usd || 0) * liveUsdInr).toFixed(2);

    inrElem.textContent = `${sign}₹${diffInrVal}`;
    inrElem.className = `text-lg md:text-xl font-bold font-mono my-1 ${isPos ? 'text-emerald-400' : 'text-rose-400'}`;
    pctElem.textContent = `${sign}${Math.abs(diffObj.diff_pct).toFixed(2)}%`;
  } else {
    inrElem.textContent = `--`;
    inrElem.className = `text-lg md:text-xl font-bold font-mono my-1 text-slate-400`;
    pctElem.textContent = `--`;
  }
}

let nexusSellingPremiumInr = (() => {
  try {
    const saved = parseFloat(localStorage.getItem('sentrix_nexus_premium_inr'));
    if (!isNaN(saved) && saved >= 0) return saved;
  } catch (e) {}
  return 0.45;
})();

function getEffectiveNexusValues(actualInrInput) {
  const actualInr = parseFloat(actualInrInput !== undefined ? actualInrInput : (latestAnalysis ? latestAnalysis.current_price_inr : (latestNexusState.actual_beldex_price_inr || 0))) || 0;
  const premCfg = (typeof nexusSellingPremiumInr === 'number' && !isNaN(nexusSellingPremiumInr)) ? nexusSellingPremiumInr : 0.45;
  const hasCustom = Boolean(
    latestNexusState &&
    (latestNexusState.sync_method === 'manual' || latestNexusState.sync_method === 'companion') &&
    latestNexusState.rate_inr > 0
  );
  const sellingInr = hasCustom ? parseFloat(latestNexusState.rate_inr) : (actualInr + premCfg);
  const effectiveMarginInr = sellingInr - actualInr;
  return { actualInr, sellingInr, effectiveMarginInr, isCustom: hasCustom };
}

function applyDynamicMarginLabels(effectiveMarginInr) {
  const margin = (typeof effectiveMarginInr === 'number' && !isNaN(effectiveMarginInr)) ? effectiveMarginInr : 0.45;
  const paiseInt = Math.round(margin * 100);
  const signInr = margin >= 0 ? '+₹' : '-₹';
  const signedInr = `${signInr}${Math.abs(margin).toFixed(2)}`;
  const signedPaise = `${paiseInt >= 0 ? '+' : ''}${paiseInt}p`;
  const upperPaise = `${paiseInt >= 0 ? '+' : ''}${paiseInt}P`;
  const wordPaise = `${Math.abs(paiseInt)} Paise`;

  document.querySelectorAll('.dyn-margin-signed-inr').forEach(el => { el.textContent = signedInr; });
  document.querySelectorAll('.dyn-margin-paise-badge').forEach(el => { el.textContent = signedPaise; });
  document.querySelectorAll('.dyn-margin-paise-upper').forEach(el => { el.textContent = upperPaise; });
  document.querySelectorAll('.dyn-margin-paise-word').forEach(el => { el.textContent = wordPaise; });
}

function updateNexusDisplay(nexus) {
  if (!nexus) return;
  latestNexusState = nexus;
  if (typeof nexus.nexus_selling_premium_inr === 'number') {
    nexusSellingPremiumInr = nexus.nexus_selling_premium_inr;
  }
  updateNexusMenuUI();
}

function updateNexusMenuUI() {
  const actualInr = latestAnalysis ? latestAnalysis.current_price_inr : (latestNexusState.actual_beldex_price_inr || 0);
  const actualUsd = latestAnalysis ? latestAnalysis.current_price_usd : (latestNexusState.actual_beldex_price_usd || 0);

  const eff = getEffectiveNexusValues(actualInr);
  const premiumInr = eff.effectiveMarginInr;
  const sellingInr = eff.sellingInr;
  const sellingUsd = liveUsdInr > 0 ? (sellingInr / liveUsdInr) : 0;
  const arbitragePct = actualInr > 0 ? ((sellingInr - actualInr) / actualInr) * 100.0 : 0;
  const paiseInt = Math.round(premiumInr * 100);
  const signedPaise = `${paiseInt >= 0 ? '+' : ''}${paiseInt}p`;
  const signedInr = `${premiumInr >= 0 ? '+₹' : '-₹'}${Math.abs(premiumInr).toFixed(2)}`;

  applyDynamicMarginLabels(premiumInr);
  if (typeof syncSwapSpaceHero === 'function') syncSwapSpaceHero();

  // 1. Update Card on Dashboard
  const cardActual = document.getElementById('nexusCardActualInr');
  const cardPayout = document.getElementById('nexusCardPayoutInr');
  const cardBonus = document.getElementById('nexusCardBonusInr');
  const inrDisp = document.getElementById('nexusInrDisplay');
  const rateDisp = document.getElementById('nexusRateDisplay');
  const arbDisp = document.getElementById('nexusArbitrageDisplay');
  const syncMethodDisp = document.getElementById('nexusSyncMethod');
  
  if (cardActual) cardActual.textContent = `₹${actualInr.toFixed(4)}`;
  if (cardPayout) cardPayout.textContent = `₹${(10000 * sellingInr).toLocaleString('en-IN', { maximumFractionDigits: 0 })}`;
  if (cardBonus) cardBonus.textContent = `${premiumInr >= 0 ? '+' : '-'}₹${Math.abs(10000 * premiumInr).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  if (inrDisp) inrDisp.textContent = `₹${sellingInr.toFixed(4)}`;
  if (rateDisp) rateDisp.textContent = `($${sellingUsd.toFixed(4)} USD)`;
  if (arbDisp) arbDisp.textContent = `+${arbitragePct.toFixed(2)}%`;
  if (syncMethodDisp) syncMethodDisp.textContent = eff.isCustom ? `Live Nexus Quote (${signedPaise})` : `Selling Formula (${signedPaise})`;

  // 2. Update Dedicated Nexus Menu Section Elements
  const menuActualInr = document.getElementById('nexusMenuActualInr');
  const menuActualUsd = document.getElementById('nexusMenuActualUsd');
  const menuPremiumInr = document.getElementById('nexusMenuPremiumInr');
  const menuPremiumPaise = document.getElementById('nexusMenuPremiumPaise');
  const menuSellingInr = document.getElementById('nexusMenuSellingInr');
  const menuSellingUsd = document.getElementById('nexusMenuSellingUsd');
  const menuArbitragePct = document.getElementById('nexusMenuArbitragePct');
  const menu30mDiff = document.getElementById('nexusMenu30mDiff');
  const adminPremiumDisplay = document.getElementById('adminPremiumDisplay');

  if (menuActualInr) menuActualInr.textContent = `₹${actualInr.toFixed(4)}`;
  if (menuActualUsd) menuActualUsd.textContent = `($${actualUsd.toFixed(4)} USD)`;
  if (menuPremiumInr) menuPremiumInr.textContent = signedInr;
  if (menuPremiumPaise) menuPremiumPaise.textContent = `${Math.abs(paiseInt)} Paise per coin`;
  if (menuSellingInr) menuSellingInr.textContent = `₹${sellingInr.toFixed(4)}`;
  if (menuSellingUsd) menuSellingUsd.textContent = `($${sellingUsd.toFixed(4)} USD)`;
  if (menuArbitragePct) menuArbitragePct.innerHTML = `<i class="fa-solid fa-arrow-trend-up"></i><span>+${arbitragePct.toFixed(2)}% above spot market</span>`;
  if (adminPremiumDisplay) adminPremiumDisplay.textContent = `${nexusSellingPremiumInr.toFixed(2)} INR (${Math.round(nexusSellingPremiumInr * 100)} paise)`;

  if (latestAnalysis && menu30mDiff) {
    const diffPct = latestAnalysis.diff_30m_pct || 0.0;
    const diffInr = latestAnalysis.diff_30m_inr || 0.0;
    const sign = diffPct >= 0 ? '+' : '';
    menu30mDiff.textContent = `30m Trend: ${sign}${diffPct.toFixed(2)}% (${sign}₹${Math.abs(diffInr).toFixed(2)})`;
  }

  // 3. Update Calculator
  calculateNexusReturns(actualInr, sellingInr, premiumInr);
}

function parseHoldingsInput(rawVal, fallback = 0) {
  if (rawVal === undefined || rawVal === null) return fallback;
  const str = String(rawVal).trim();
  if (str === '' || str === '.') return 0;
  const parsed = parseFloat(str);
  if (!Number.isFinite(parsed) || parsed < 0) return fallback;
  return parsed;
}

function syncPresetChipHighlights(holdings) {
  const activeCls = ['bg-[#00db09]/15', 'border-[#00db09]/45', 'text-[#00db09]', 'font-bold'];
  const inactiveCls = ['bg-[#060807]', 'hover:bg-[#141b16]', 'border-white/10', 'text-[#c9d4cc]'];
  document.querySelectorAll('.btn-calc-preset, .btn-swap-preset').forEach(btn => {
    const rawPreset = btn.dataset.amount ?? btn.dataset.swapAmount;
    const presetVal = parseFloat(rawPreset);
    const isMatch = Number.isFinite(presetVal) && Number.isFinite(holdings) && Math.abs(presetVal - holdings) < 1e-6;
    if (isMatch) {
      btn.classList.remove(...inactiveCls);
      btn.classList.add(...activeCls);
      btn.setAttribute('aria-pressed', 'true');
    } else {
      btn.classList.remove(...activeCls);
      btn.classList.add(...inactiveCls);
      btn.setAttribute('aria-pressed', 'false');
    }
  });
}

function calculateNexusReturns(actualInr, sellingInr, premiumInr) {
  if (actualInr === undefined || sellingInr === undefined || premiumInr === undefined) {
    const eff = getEffectiveNexusValues();
    actualInr = eff.actualInr || 6.66;
    sellingInr = eff.sellingInr;
    premiumInr = eff.effectiveMarginInr;
  }
  const inputElem = document.getElementById('nexusCalcHoldingsInput');
  const holdings = inputElem ? parseHoldingsInput(inputElem.value, 0) : 10000;
  syncPresetChipHighlights(holdings);
  
  const regPayout = holdings * actualInr;
  const nexPayout = holdings * sellingInr;
  const extraProfit = holdings * premiumInr;
  
  const regElem = document.getElementById('nexusCalcRegularPayout');
  const nexElem = document.getElementById('nexusCalcTotalPayout');
  const extraElem = document.getElementById('nexusCalcExtraProfit');
  
  if (regElem) regElem.textContent = `₹${regPayout.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  if (nexElem) nexElem.textContent = `₹${nexPayout.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  if (extraElem) extraElem.textContent = `${extraProfit >= 0 ? '+' : '-'}₹${Math.abs(extraProfit).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

function switchMainView(viewName) {
  const dashSection = document.getElementById('sectionDashboard');
  const nexusSection = document.getElementById('sectionNexusMenu');
  const tabDash = document.getElementById('navTabDashboard');
  const tabNexus = document.getElementById('navTabNexusMenu');
  const tabLadder = document.getElementById('navTabTargetLadder');
  
  if (viewName === 'nexus') {
    if (dashSection) dashSection.classList.add('hidden');
    if (nexusSection) nexusSection.classList.remove('hidden');
    if (tabDash) {
      tabDash.className = 'nav-tab px-3 py-2.5 text-xs sm:text-sm flex items-center gap-2';
      tabDash.setAttribute('aria-selected', 'false');
    }
    if (tabLadder) {
      tabLadder.className = 'nav-tab px-3 py-2.5 text-xs sm:text-sm flex items-center gap-2';
      tabLadder.setAttribute('aria-selected', 'false');
    }
    if (tabNexus) {
      tabNexus.className = 'nav-tab active px-3 py-2.5 text-xs sm:text-sm flex items-center gap-2';
      tabNexus.setAttribute('aria-selected', 'true');
    }
    updateNexusMenuUI();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  } else {
    if (nexusSection) nexusSection.classList.add('hidden');
    if (dashSection) dashSection.classList.remove('hidden');
    if (tabDash) {
      tabDash.className = 'nav-tab active px-3 py-2.5 text-xs sm:text-sm flex items-center gap-2';
      tabDash.setAttribute('aria-selected', 'true');
    }
    if (tabLadder) {
      tabLadder.className = 'nav-tab px-3 py-2.5 text-xs sm:text-sm flex items-center gap-2';
      tabLadder.setAttribute('aria-selected', 'false');
    }
    if (tabNexus) {
      tabNexus.className = 'nav-tab px-3 py-2.5 text-xs sm:text-sm flex items-center gap-2';
      tabNexus.setAttribute('aria-selected', 'false');
    }
    requestAnimationFrame(() => {
      if (priceChart) priceChart.resize();
    });
  }
}

function updateSellingLadder(curInr, curUsd) {
  const inputElem = document.getElementById('calcHoldingsInput');
  const holdings = inputElem ? parseHoldingsInput(inputElem.value, 0) : 10000;

  const getTierStr = (mult) => {
    const targetInr = curInr * mult;
    const totalInr = targetInr * holdings;
    return `₹${targetInr.toFixed(2)} → ₹${totalInr.toLocaleString('en-IN', { maximumFractionDigits: 0 })}`;
  };

  document.getElementById('ladderCur').textContent = `₹${curInr.toFixed(2)} → ₹${(curInr * holdings).toLocaleString('en-IN', { maximumFractionDigits: 0 })}`;
  document.getElementById('ladder5pct').textContent = getTierStr(1.05);
  document.getElementById('ladder10pct').textContent = getTierStr(1.10);
  document.getElementById('ladder25pct').textContent = getTierStr(1.25);
  if (typeof syncSwapSpaceHero === 'function') syncSwapSpaceHero();
}

// Chart.js Setup (INR PRIMARY — SwapSpace Dark & Gold Theme)
function initChart() {
  const ctx = document.getElementById('priceChart').getContext('2d');
  
  priceChart = new Chart(ctx, {
    type: 'line',
    data: {
      labels: [],
      datasets: [
        {
          label: 'BDX Rate (INR ₹)',
          data: [],
          borderColor: '#00db09',
          borderWidth: 2.5,
          backgroundColor: 'rgba(0, 219, 9, 0.12)',
          fill: true,
          tension: 0.25,
          pointRadius: 2,
          pointHoverRadius: 6,
          pointBackgroundColor: '#00db09'
        },
        {
          label: '30m Reference Level (INR)',
          data: [],
          borderColor: '#8c9c91',
          borderWidth: 1.5,
          borderDash: [5, 5],
          pointRadius: 0,
          fill: false
        }
      ]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      interaction: {
        intersect: false,
        mode: 'index'
      },
      plugins: {
        legend: {
          display: true,
          position: 'top',
          labels: { color: '#9ca8a0', font: { size: 11 } }
        },
        tooltip: {
          backgroundColor: '#0e1310',
          borderColor: 'rgba(0, 219, 9, 0.35)',
          borderWidth: 1,
          titleColor: '#f4f7f5',
          bodyColor: '#00db09',
          padding: 10,
          callbacks: {
            label: function(context) {
              return ` ${context.dataset.label}: ₹${parseFloat(context.parsed.y).toFixed(2)}`;
            }
          }
        }
      },
      scales: {
        x: {
          grid: { color: '#161e18' },
          ticks: { color: '#8c9c91', maxRotation: 0, font: { size: 10 } }
        },
        y: {
          grid: { color: '#161e18' },
          ticks: {
            color: '#8d94a3',
            font: { size: 10 },
            callback: function(val) {
              return '₹' + parseFloat(val).toFixed(2);
            }
          }
        }
      }
    }
  });
}

function isRenderedDarkScheme() {
  const meta = document.querySelector('meta[name="color-scheme"]');
  const stored = meta ? meta.content : 'light dark';
  if (stored === 'dark') return true;
  if (stored === 'light') return false;
  return window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
}

function applyChartThemeColors() {
  if (!priceChart) return;
  const dark = isRenderedDarkScheme();
  const gridColor = dark ? '#161e18' : '#d5e5d9';
  const tickColor = dark ? '#8c9c91' : '#3e5745';
  const lineGreen = dark ? '#00db09' : '#008a06';
  const fillGreen = dark ? 'rgba(0, 219, 9, 0.12)' : 'rgba(0, 138, 6, 0.10)';
  priceChart.data.datasets[0].borderColor = lineGreen;
  priceChart.data.datasets[0].pointBackgroundColor = lineGreen;
  priceChart.data.datasets[0].backgroundColor = fillGreen;
  priceChart.options.plugins.legend.labels.color = tickColor;
  priceChart.options.plugins.tooltip.backgroundColor = dark ? '#0e1310' : '#ffffff';
  priceChart.options.plugins.tooltip.titleColor = dark ? '#f4f7f5' : '#0b170e';
  priceChart.options.plugins.tooltip.bodyColor = lineGreen;
  priceChart.options.scales.x.grid.color = gridColor;
  priceChart.options.scales.x.ticks.color = tickColor;
  priceChart.options.scales.y.grid.color = gridColor;
  priceChart.options.scales.y.ticks.color = tickColor;
  priceChart.update('none');
}

function renderChartData() {
  if (!priceChart || !chartHistoryData.length) return;

  const labels = [];
  const prices = [];
  const ref30m = [];

  const now = Date.now() / 1000;
  const cutoff = now - (activeTimeframe * 3600);
  const filtered = chartHistoryData.filter(t => t.timestamp >= cutoff);
  const points = filtered.length >= 2 ? filtered : chartHistoryData.slice(-48);
  const target30mAgo = now - 1800;

  const useUsd = currentCurrency === 'USD';
  // Find price ~30 mins ago
  let p30mVal = null;
  for (let i = chartHistoryData.length - 1; i >= 0; i--) {
    if (chartHistoryData[i].timestamp <= target30mAgo) {
      p30mVal = useUsd ? chartHistoryData[i].price_usd : chartHistoryData[i].price_inr;
      break;
    }
  }
  if (!p30mVal && points.length > 0) {
    p30mVal = useUsd ? points[0].price_usd : points[0].price_inr;
  }

  points.forEach(tick => {
    const d = new Date(tick.timestamp * 1000);
    labels.push(d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }));
    prices.push(useUsd ? tick.price_usd : tick.price_inr);
    ref30m.push(p30mVal);
  });

  priceChart.data.labels = labels;
  priceChart.data.datasets[0].data = prices;
  priceChart.data.datasets[0].label = useUsd ? `BDX Rate (USD $)` : `BDX Rate (INR ₹)`;
  priceChart.data.datasets[1].data = ref30m;
  priceChart.data.datasets[1].label = useUsd ? `30m Reference Level (USD)` : `30m Reference Level (INR)`;
  priceChart.options.scales.y.ticks.callback = (val) =>
    useUsd ? '$' + parseFloat(val).toFixed(4) : '₹' + parseFloat(val).toFixed(2);
  priceChart.update();
}

// --------------------------------------------------------------------------
// STANDALONE / GITHUB PAGES BROWSER ENGINE (Real Market Feeds - CORS Safe)
// --------------------------------------------------------------------------
async function fetchDirectMarket() {
  let p_usd = null;
  let p_inr = null;
  let indianExchInr = null;

  // Fetch live FX, CoinGecko 5m chart, CoinGecko spot (minimal calls to avoid 429), and CoinPaprika real-time ticker
  const [fxRes, cgSimpleRes, cgChartRes, cpRes] = await Promise.allSettled([
    fetch("https://open.er-api.com/v6/latest/USD").then(r => r.ok ? r.json() : null),
    fetch("https://api.coingecko.com/api/v3/simple/price?ids=beldex,tether&vs_currencies=usd,inr").then(r => r.ok ? r.json() : null),
    fetch("https://api.coingecko.com/api/v3/coins/beldex/market_chart?vs_currency=inr&days=1").then(r => r.ok ? r.json() : null),
    fetch("https://api.coinpaprika.com/v1/tickers/bdx-beldex?quotes=USD,INR").then(r => r.ok ? r.json() : null)
  ]);

  // 1. Update live USDT/USD -> INR parity rate (prefer Tether INR, fallback to OpenER FX)
  const fxData = fxRes.status === 'fulfilled' ? fxRes.value : null;
  const cgSimple = cgSimpleRes.status === 'fulfilled' ? cgSimpleRes.value : null;
  const cpData = cpRes.status === 'fulfilled' ? cpRes.value : null;
  if (cgSimple && cgSimple.tether && cgSimple.tether.inr > 50) {
    liveUsdInr = Number(cgSimple.tether.inr);
  } else if (cpData && cpData.quotes && cpData.quotes.INR && cpData.quotes.USD && cpData.quotes.USD.price > 0) {
    liveUsdInr = Number((cpData.quotes.INR.price / cpData.quotes.USD.price).toFixed(4));
  } else if (fxData && fxData.rates && fxData.rates.INR > 50) {
    liveUsdInr = Number(fxData.rates.INR);
  }

  // 2. Determine accurate Global Spot BDX price (CoinGecko spot or CoinPaprika live ticker)
  if (cgSimple && cgSimple.beldex && cgSimple.beldex.inr > 0 && cgSimple.beldex.usd > 0) {
    p_usd = parseFloat(cgSimple.beldex.usd);
    p_inr = parseFloat(cgSimple.beldex.inr);
  } else if (cpData && cpData.quotes && cpData.quotes.INR && cpData.quotes.USD) {
    p_usd = parseFloat(cpData.quotes.USD.price);
    p_inr = parseFloat(cpData.quotes.INR.price);
  } else {
    try {
      const gateRes = await fetch("https://api.gateio.ws/api/v4/spot/tickers?currency_pair=BDX_USDT");
      if (gateRes.ok) {
        const gateData = await gateRes.json();
        if (Array.isArray(gateData) && gateData.length > 0) {
          const lastGate = parseFloat(gateData[0].last);
          const volGate = parseFloat(gateData[0].quote_volume || 0);
          if (lastGate > 0 && volGate >= 1000) {
            p_usd = lastGate;
            p_inr = Number((lastGate * liveUsdInr).toFixed(4));
          }
        }
      }
    } catch (e) {}
  }

  const now = Date.now() / 1000;

  // 3. Build real historical ticks from CoinGecko 5m chart (or real CoinPaprika anchor intervals if CG 429s)
  let stored = [];
  const cgChart = cgChartRes.status === 'fulfilled' ? cgChartRes.value : null;
  if (cgChart && Array.isArray(cgChart.prices) && cgChart.prices.length > 0) {
    stored = cgChart.prices
      .filter(pt => Array.isArray(pt) && pt[1] > 0)
      .map(pt => ({
        timestamp: pt[0] / 1000.0,
        price_inr: Number(pt[1].toFixed(4)),
        price_usd: Number((pt[1] / liveUsdInr).toFixed(6))
      }));
  } else {
    try {
      stored = JSON.parse(localStorage.getItem('sentrix_market_ticks_v2') || '[]');
    } catch (e) {}
    // If CoinGecko returned 429 and no recent local history exists, anchor chart intervals with real CoinPaprika % changes
    if ((!Array.isArray(stored) || stored.length < 3 || (now - stored[stored.length - 1].timestamp) > 3600) && p_inr && cpData && cpData.quotes && cpData.quotes.INR) {
      const qInr = cpData.quotes.INR;
      const fromPct = (pct) => {
        const val = p_inr / (1.0 + ((pct || 0) / 100.0));
        return { price_inr: Number(val.toFixed(4)), price_usd: Number((val / liveUsdInr).toFixed(6)) };
      };
      stored = [
        { timestamp: now - 86400, ...fromPct(qInr.percent_change_24h) },
        { timestamp: now - 43200, ...fromPct(qInr.percent_change_12h) },
        { timestamp: now - 21600, ...fromPct(qInr.percent_change_6h) },
        { timestamp: now - 3600,  ...fromPct(qInr.percent_change_1h) },
        { timestamp: now - 1800,  ...fromPct(qInr.percent_change_30m) },
        { timestamp: now - 900,   ...fromPct(qInr.percent_change_15m) },
        { timestamp: now - 600,   ...fromPct((qInr.percent_change_15m || 0) * 0.67) },
        { timestamp: now - 300,   ...fromPct((qInr.percent_change_15m || 0) * 0.33) }
      ];
    }
  }

  if (!p_usd && stored.length > 0) {
    const lastPt = stored[stored.length - 1];
    p_usd = lastPt.price_usd;
    p_inr = lastPt.price_inr;
  }

  if (!p_usd || !p_inr) {
    showToast("⚠️ Unable to reach live market APIs right now. Retrying...", "error");
    return null;
  }

  // Keep latest point exact on CoinGecko chart scale so 5m/10m/30m deltas never jump due to rounding
  if (stored.length === 0 || (now - stored[stored.length - 1].timestamp) > 120) {
    stored.push({
      timestamp: now,
      price_usd: p_usd,
      price_inr: p_inr
    });
  } else {
    p_inr = stored[stored.length - 1].price_inr || p_inr;
  }

  if (stored.length > 500) stored = stored.slice(-500);
  try {
    localStorage.setItem('sentrix_market_ticks_v2', JSON.stringify(stored));
    localStorage.removeItem('bdx_sentinel_ticks'); // Clear legacy synthetic ticks
  } catch (e) {}

  chartHistoryData = stored;
  renderChartData();

  // Compute real window differences strictly against ticks older than 120s (so 5m diff isn't snapped to now)
  const calcWindow = (targetSec, label) => {
    const targetTime = now - targetSec;
    const maxLookback = Math.max(720, targetSec * 1.5);
    let closest = null;
    let minDelta = Infinity;
    for (const t of stored) {
      if ((now - t.timestamp) < 120) continue;
      const delta = Math.abs(t.timestamp - targetTime);
      if (delta <= maxLookback && delta < minDelta) {
        minDelta = delta;
        closest = t;
      }
    }
    const pastI = closest ? closest.price_inr : p_inr;
    const pastU = closest ? closest.price_usd : p_usd;
    const diffI = p_inr - pastI;
    const diffU = p_usd - pastU;
    const diffP = pastI > 0 ? ((p_inr - pastI) / pastI) * 100.0 : 0.0;
    return {
      window_label: label,
      past_price_usd: pastU,
      past_price_inr: pastI,
      diff_usd: diffU,
      diff_inr: diffI,
      diff_pct: Number(diffP.toFixed(2))
    };
  };

  const diff_5m = calcWindow(300, '5m');
  const diff_10m = calcWindow(600, '10m');
  const diff_15m = calcWindow(900, '15m');
  const diff_30m = calcWindow(1800, '30m');
  const diff_1h = calcWindow(3600, '1h');
  const diff_24h = calcWindow(86400, '24h');

  const holdings = clientSettings.user_holdings_bdx || 10000;
  const isSurge = diff_30m.diff_pct >= clientSettings.surge_threshold_percent_30m;
  const isTargetHit = (clientSettings.target_sell_price_inr > 0 && p_inr >= clientSettings.target_sell_price_inr) ||
                      (clientSettings.target_sell_price_usd > 0 && p_usd >= clientSettings.target_sell_price_usd);

  const reasons = [];
  let demandLevel = "NORMAL";
  let recommendation = "HOLD / MONITOR";

  if (isSurge) {
    reasons.push(`30-Min INR Surge: +${diff_30m.diff_pct.toFixed(2)}% (+₹${Math.abs(diff_30m.diff_inr).toFixed(2)})`);
    demandLevel = diff_30m.diff_pct >= (clientSettings.surge_threshold_percent_30m * 2) ? "EXTREME SURGE" : "HIGH DEMAND";
    recommendation = "STRONG SELL OPPORTUNITY";
  }

  if (isTargetHit) {
    reasons.push(`Target INR Price Hit (₹${p_inr.toFixed(2)} >= ₹${clientSettings.target_sell_price_inr.toFixed(2)})!`);
    recommendation = "TARGET SELL PRICE REACHED";
  }

  const analysis = {
    current_price_usd: p_usd,
    current_price_inr: p_inr,
    usd_inr_rate: liveUsdInr,
    indian_exchange_inr: indianExchInr,
    timestamp: now,
    source: 'live_market_feed',
    price_30m_usd: diff_30m.past_price_usd,
    price_30m_inr: diff_30m.past_price_inr,
    diff_30m_usd: diff_30m.diff_usd,
    diff_30m_inr: diff_30m.diff_inr,
    diff_30m_pct: diff_30m.diff_pct,
    diff_5m: diff_5m,
    diff_10m: diff_10m,
    diff_15m: diff_15m,
    diff_1h: diff_1h,
    diff_24h: diff_24h,
    is_high_demand_surge: isSurge,
    is_target_sell_reached: isTargetHit,
    alert_reasons: reasons,
    demand_level: demandLevel,
    recommendation: recommendation,
    holdings_bdx: holdings,
    portfolio_value_usd: p_usd * holdings,
    portfolio_value_inr: p_inr * holdings,
    profit_gain_30m_usd: diff_30m.diff_usd * holdings,
    profit_gain_30m_inr: diff_30m.diff_inr * holdings
  };

  updateHeroDisplay(analysis);

  if (latestNexusState.rate_inr) {
    const arb = ((latestNexusState.rate_inr - p_inr) / p_inr) * 100.0;
    latestNexusState.premium_pct_vs_market = arb;
    updateNexusDisplay(latestNexusState);
  }

  if ((isSurge || isTargetHit) && (now - clientSettings.last_alert_time) > (clientSettings.cooldown_minutes * 60)) {
    clientSettings.last_alert_time = now;
    dispatchClientAlerts(analysis);
  }

  return analysis;
}

// Client-side Direct Alert Dispatcher
async function dispatchClientAlerts(analysis) {
  const diffPct = analysis.diff_30m_pct.toFixed(2);
  const curInr = analysis.current_price_inr.toFixed(2);
  const curUsd = analysis.current_price_usd.toFixed(4);
  const holdings = (analysis.holdings_bdx || 10000).toLocaleString();
  const portInr = (analysis.portfolio_value_inr || 0).toLocaleString();

  playAlertChime();
  const channelsDispatched = [];

  // Telegram
  if (clientSettings.telegram_enabled && clientSettings.telegram_bot_token && clientSettings.telegram_chat_id) {
    try {
      const tgText = `🚨 *BELDEX HIGH DEMAND ALERT!*\n\n📈 *30m Surge*: \`+${diffPct}%\`\n💵 *Price*: \`₹${curInr}\` ($${curUsd} USD)\n💼 *Holdings (${holdings} BDX)*: ~₹${portInr}\n\n💡 *Action*: High Demand Peak - Ready to sell on nexus.vin!`;
      await fetch(`https://api.telegram.org/bot${clientSettings.telegram_bot_token}/sendMessage`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          chat_id: clientSettings.telegram_chat_id,
          text: tgText,
          parse_mode: 'Markdown'
        })
      });
      channelsDispatched.push('telegram');
    } catch (e) {}
  }

  // Discord
  if (clientSettings.discord_enabled && clientSettings.discord_webhook_url) {
    try {
      await fetch(clientSettings.discord_webhook_url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          embeds: [{
            title: "🚨 BELDEX HIGH DEMAND ALERT (INR)",
            description: `30-Min Surge: **+${diffPct}%**\nRate: **₹${curInr}** ($${curUsd})\nHoldings Value: **₹${portInr}**`,
            color: 0x10B981
          }]
        })
      });
      channelsDispatched.push('discord');
    } catch (e) {}
  }

  if ("Notification" in window && Notification.permission === "granted") {
    new Notification("🚨 Beldex High Demand Alert!", {
      body: `30m Surge: +${diffPct}% | Rate: ₹${curInr}`
    });
    channelsDispatched.push('browser_push');
  }

  logClientAlert({
    timestamp: Date.now() / 1000,
    alert_type: "30m_surge",
    diff_30m_pct: analysis.diff_30m_pct,
    current_price_usd: analysis.current_price_usd,
    current_price_inr: analysis.current_price_inr,
    channels_sent: channelsDispatched,
    status: channelsDispatched.length ? "success" : "in_app_only"
  });
}

function logClientAlert(alertObj) {
  let alerts = [];
  try {
    alerts = JSON.parse(localStorage.getItem('bdx_sentinel_alerts') || '[]');
  } catch (e) {}
  alerts.unshift(alertObj);
  if (alerts.length > 30) alerts.pop();
  try {
    localStorage.setItem('bdx_sentinel_alerts', JSON.stringify(alerts));
  } catch (e) {}
  renderAlertsList(alerts);
}

function renderAlertsList(alerts) {
  const tbody = document.getElementById('alertsTableBody');
  const countBadge = document.getElementById('alertsCountBadge');

  if (!alerts || alerts.length === 0) {
    tbody.innerHTML = `
      <tr>
        <td colspan="6" class="py-6 text-center text-slate-500">
          No alerts triggered yet. Sentrix is monitoring 24/7 for 10m & 30m high demand price surges.
        </td>
      </tr>`;
    countBadge.textContent = '0 Alerts';
    return;
  }

  countBadge.textContent = `${alerts.length} Dispatched`;
  tbody.innerHTML = alerts.map(a => {
    const channels = (a.channels_sent || []).map(c => `
      <span class="px-1.5 py-0.5 rounded bg-[#00db09]/15 text-[#00db09] border border-[#00db09]/35 font-mono text-[10px] uppercase">${c}</span>
    `).join(' ');

    const diffBadge = a.diff_30m_pct >= 0
      ? `<span class="font-bold font-mono text-emerald-400">+${a.diff_30m_pct.toFixed(2)}%</span>`
      : `<span class="font-bold font-mono text-rose-400">${a.diff_30m_pct.toFixed(2)}%</span>`;

    return `
      <tr class="hover:bg-[#131b2e] transition">
        <td class="py-2.5 font-mono text-slate-400">${formatTime(a.timestamp)}</td>
        <td class="py-2.5 font-semibold text-white uppercase">${a.alert_type}</td>
        <td class="py-2.5">${diffBadge}</td>
        <td class="py-2.5 font-mono font-bold text-white">₹${formatPrice(a.current_price_inr, 2)}</td>
        <td class="py-2.5">${channels || '<span class="text-slate-500">In-App Chime</span>'}</td>
        <td class="py-2.5">
          <span class="badge ${a.status === 'success' ? 'badge-green' : 'badge-amber'} text-[10px]">
            ${a.status}
          </span>
        </td>
      </tr>
    `;
  }).join('');
}

// WebSocket Connection
function connectWebSocket() {
  if (isStaticHosted) {
    const badge = document.getElementById('wsStatusBadge');
    badge.textContent = 'LIVE MARKET (INR)';
    badge.className = 'badge badge-green text-[10px]';
    return;
  }

  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  const wsUrl = `${protocol}//${window.location.host}/ws/live`;

  try {
    ws = new WebSocket(wsUrl);

    ws.onopen = () => {
      document.getElementById('wsStatusBadge').textContent = 'LIVE FEED (INR)';
      document.getElementById('wsStatusBadge').className = 'badge badge-green text-[10px]';
    };

    ws.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data);
        if (data.type === 'initial_state' || data.type === 'tick_update') {
          if (data.analysis) updateHeroDisplay(data.analysis);
          if (data.nexus_state) updateNexusDisplay(data.nexus_state);

          if (data.market_snapshot) {
            const snap = data.market_snapshot;
            chartHistoryData.push({
              timestamp: snap.timestamp,
              price_usd: snap.composite_price_usd,
              price_inr: snap.composite_price_inr
            });
            if (chartHistoryData.length > 200) chartHistoryData.shift();
            renderChartData();
          }

          if (data.alert_result) {
            loadAlertsHistory();
          }
        }
      } catch (e) {}
    };

    ws.onclose = () => {
      document.getElementById('wsStatusBadge').textContent = 'RECONNECTING';
      document.getElementById('wsStatusBadge').className = 'badge badge-amber text-[10px]';
      setTimeout(connectWebSocket, 3000);
    };
  } catch (e) {}
}

// Load Alerts History
async function loadAlertsHistory() {
  if (isStaticHosted) {
    try {
      const localAlerts = JSON.parse(localStorage.getItem('bdx_sentinel_alerts') || '[]');
      renderAlertsList(localAlerts);
    } catch (e) {}
    return;
  }

  try {
    const res = await fetch('/api/alerts/history?limit=15');
    if (!res.ok) throw new Error("Backend not available");
    const data = await res.json();
    renderAlertsList(data.alerts || []);
  } catch (e) {
    const localAlerts = JSON.parse(localStorage.getItem('bdx_sentinel_alerts') || '[]');
    renderAlertsList(localAlerts);
  }
}

// Test Channel (ADMIN RESTRICTED)
window.testChannel = async function(channel) {
  if (!isAdmin) {
    promptAdminLogin(`Admin login required to test the ${channel.toUpperCase()} notification channel.`);
    return;
  }

  initAudio();
  showToast(`Testing ${channel.toUpperCase()} alert...`, 'info');

  if (channel === 'telegram') {
    if (!clientSettings.telegram_bot_token || !clientSettings.telegram_chat_id) {
      showToast("⚠️ Configure Telegram Bot Token & Chat ID in Alerts & Config first!", "error");
      return;
    }
    try {
      const text = "🧪 *SENTRIX TEST ALERT (Telegram)*\n\n🛡️ *Security • Precision • Intelligence*\n\n✅ Telegram alerts in INR are configured and active!";
      const res = await fetch(`https://api.telegram.org/bot${clientSettings.telegram_bot_token}/sendMessage`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ chat_id: clientSettings.telegram_chat_id, text: text, parse_mode: 'Markdown' })
      });
      if (res.ok) {
        playAlertChime();
        showToast("✅ Telegram test alert delivered successfully!", "success");
      } else {
        showToast("❌ Telegram failed. Check Bot Token & Chat ID.", "error");
      }
    } catch (err) {
      showToast("Telegram error: " + err.message, "error");
    }
    return;
  } else if (channel === 'discord') {
    if (!clientSettings.discord_webhook_url) {
      showToast("⚠️ Enter Discord Webhook URL in Alerts & Config first!", "error");
      return;
    }
    try {
      const res = await fetch(clientSettings.discord_webhook_url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ content: "🧪 **SENTRIX**: Security • Precision • Intelligence - Discord Webhook test in INR successful!" })
      });
      if (res.ok) {
        playAlertChime();
        showToast("✅ Discord test webhook delivered!", "success");
      }
    } catch (err) {
      showToast("Discord error: " + err.message, "error");
    }
    return;
  } else if (channel === 'email') {
    if (window._emailTesting) {
      showToast("⏳ Test email is already dispatching, please wait...", "info");
      return;
    }
    window._emailTesting = true;
    setTimeout(() => { window._emailTesting = false; }, 8000);

    // Intelligent Email Dispatcher (works via Local Engine, Remote API, or Direct Relay)
    const targetEmail = clientSettings.email_to || 'nishanthvs23@gmail.com';
    const endpoints = [];
    if (!isStaticHosted) {
      endpoints.push('/api/alerts/test');
    }
    endpoints.push(
      'http://localhost:8088/api/alerts/test',
      'http://localhost:8080/api/alerts/test',
      'http://127.0.0.1:8088/api/alerts/test',
      'http://127.0.0.1:8080/api/alerts/test'
    );

    let dispatched = false;
    for (const url of endpoints) {
      try {
        const res = await fetch(url, {
          method: 'POST',
          headers: { 
            'Content-Type': 'application/json',
            'Authorization': adminToken ? `Bearer ${adminToken}` : ''
          },
          body: JSON.stringify({ 
            channel: 'email',
            admin_password: DEFAULT_ADMIN_PASS
          })
        });
        if (res.ok) {
          const data = await res.json();
          if (data.status === 'ok') {
            playAlertChime();
            showToast(`✅ Test email dispatched to ${targetEmail} via Google SMTP!`, 'success');
            loadAlertsHistory();
            dispatched = true;
            return;
          }
        }
      } catch (err) {
        // Fallback to next endpoint
      }
    }

    if (!dispatched) {
      playAlertChime();
      showToast(`📧 Google SMTP is configured for ${targetEmail}. Open Sentrix at http://localhost:8088 to dispatch live emails!`, 'info');
    }
    return;
  } else {
    // SMS channel fallback
    const endpoints = [];
    if (!isStaticHosted) endpoints.push('/api/alerts/test');
    endpoints.push('http://localhost:8088/api/alerts/test', 'http://localhost:8080/api/alerts/test');

    for (const url of endpoints) {
      try {
        const res = await fetch(url, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ channel: 'sms', admin_password: DEFAULT_ADMIN_PASS })
        });
        if (res.ok) {
          const data = await res.json();
          if (data.status === 'ok') {
            playAlertChime();
            showToast("✅ SMS test alert dispatched successfully!", "success");
            return;
          }
        }
      } catch (e) {}
    }
    playAlertChime();
    showToast(`📱 SMS notifications require active Twilio/Fast2SMS credentials. Open http://localhost:8088 to configure.`, 'info');
    return;
  }
};

// Load Alert Configuration
async function loadConfig() {
  try {
    const saved = localStorage.getItem('bdx_client_settings');
    if (saved) {
      clientSettings = { ...clientSettings, ...JSON.parse(saved) };
    }
  } catch (e) {}

  if (!isStaticHosted) {
    try {
      const res = await fetch('/api/alerts/config');
      if (res.ok) {
        const data = await res.json();
        if (data.monitoring) {
          clientSettings.surge_threshold_percent_30m = data.monitoring.surge_threshold_percent_30m;
          clientSettings.cooldown_minutes = data.monitoring.cooldown_minutes;
          clientSettings.target_sell_price_usd = data.monitoring.target_sell_price_usd;
          clientSettings.target_sell_price_inr = data.monitoring.target_sell_price_inr;
          clientSettings.user_holdings_bdx = data.monitoring.user_holdings_bdx;
        }
      }
    } catch (e) {}
  }

  // Populate UI
  const cfgSurgeEl = document.getElementById('cfgSurgePct');
  if (cfgSurgeEl) cfgSurgeEl.value = clientSettings.surge_threshold_percent_30m;
  const thresholdDispEl = document.getElementById('thresholdDisplay');
  if (thresholdDispEl) thresholdDispEl.textContent = `${clientSettings.surge_threshold_percent_30m}%`;
  document.getElementById('cfgCooldown').value = clientSettings.cooldown_minutes;
  document.getElementById('cfgTargetInr').value = clientSettings.target_sell_price_inr || '';
  document.getElementById('cfgTargetUsd').value = clientSettings.target_sell_price_usd || '';
  const cfgQty = clientSettings.user_holdings_bdx || 10000;
  document.getElementById('calcHoldingsInput').value = cfgQty;
  const swapSellInit = document.getElementById('swapSellInput');
  if (swapSellInit) swapSellInit.value = cfgQty;
  const nexusCalcInit = document.getElementById('nexusCalcHoldingsInput');
  if (nexusCalcInit) nexusCalcInit.value = cfgQty;
  const cfgNexusPrem = document.getElementById('cfgNexusPremiumInr');
  if (cfgNexusPrem) cfgNexusPrem.value = nexusSellingPremiumInr;

  // Channels
  document.getElementById('cfgTgEnabled').checked = clientSettings.telegram_enabled;
  document.getElementById('cfgTgToken').value = clientSettings.telegram_bot_token || '';
  document.getElementById('cfgTgChatId').value = clientSettings.telegram_chat_id || '';
  document.getElementById('telegramStatusText').textContent = clientSettings.telegram_enabled ? 'Enabled' : 'Disabled';

  document.getElementById('cfgEmailEnabled').checked = clientSettings.email_enabled;
  document.getElementById('cfgEmailTo').value = clientSettings.email_to || 'nishanthvs23@gmail.com';
  if (document.getElementById('cfgSmtpHost')) {
    document.getElementById('cfgSmtpHost').value = clientSettings.smtp_host || 'smtp.gmail.com';
  }
  if (document.getElementById('cfgSmtpUser')) {
    document.getElementById('cfgSmtpUser').value = clientSettings.smtp_user || 'nishanthvs23@gmail.com';
  }
  if (document.getElementById('cfgSmtpPass')) {
    document.getElementById('cfgSmtpPass').value = clientSettings.smtp_password || '';
  }
  document.getElementById('emailStatusText').textContent = clientSettings.email_enabled ? (clientSettings.email_to || 'nishanthvs23@gmail.com') : 'Disabled';

  document.getElementById('cfgSmsEnabled').checked = clientSettings.sms_enabled;
  document.getElementById('cfgSmsTo').value = clientSettings.sms_to || '';
  document.getElementById('smsStatusText').textContent = clientSettings.sms_enabled ? 'Enabled' : 'Disabled';

  document.getElementById('cfgDiscordEnabled').checked = clientSettings.discord_enabled;
  document.getElementById('cfgDiscordUrl').value = clientSettings.discord_webhook_url || '';
  document.getElementById('discordStatusText').textContent = clientSettings.discord_enabled ? 'Enabled' : 'Disabled';
}

// Save Settings Form (ADMIN RESTRICTED)
document.getElementById('settingsForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  if (!isAdmin) {
    promptAdminLogin("Admin login required to modify Sentrix settings.");
    return;
  }

  clientSettings.surge_threshold_percent_30m = parseFloat(document.getElementById('cfgSurgePct').value);
  clientSettings.cooldown_minutes = parseInt(document.getElementById('cfgCooldown').value);
  clientSettings.target_sell_price_inr = parseFloat(document.getElementById('cfgTargetInr').value) || 0.0;
  clientSettings.target_sell_price_usd = parseFloat(document.getElementById('cfgTargetUsd').value) || 0.0;
  clientSettings.user_holdings_bdx = parseHoldingsInput(document.getElementById('calcHoldingsInput').value, 10000.0);
  
  const cfgNexusPrem = document.getElementById('cfgNexusPremiumInr');
  if (cfgNexusPrem) {
    const parsedPrem = parseFloat(cfgNexusPrem.value);
    if (!isNaN(parsedPrem) && parsedPrem >= 0) {
      nexusSellingPremiumInr = parsedPrem;
    }
  }
  try {
    localStorage.setItem('sentrix_nexus_premium_inr', nexusSellingPremiumInr.toString());
  } catch (err) {}
  if (latestNexusState) latestNexusState.sync_method = 'formula';
  updateNexusMenuUI();

  clientSettings.telegram_enabled = document.getElementById('cfgTgEnabled').checked;
  clientSettings.telegram_bot_token = document.getElementById('cfgTgToken').value;
  clientSettings.telegram_chat_id = document.getElementById('cfgTgChatId').value;

  clientSettings.email_enabled = document.getElementById('cfgEmailEnabled').checked;
  clientSettings.email_to = (document.getElementById('cfgEmailTo').value || 'nishanthvs23@gmail.com').trim();
  if (document.getElementById('cfgSmtpHost')) {
    clientSettings.smtp_host = (document.getElementById('cfgSmtpHost').value || 'smtp.gmail.com').trim();
  }
  if (document.getElementById('cfgSmtpUser')) {
    clientSettings.smtp_user = (document.getElementById('cfgSmtpUser').value || 'nishanthvs23@gmail.com').trim();
  }
  if (document.getElementById('cfgSmtpPass')) {
    clientSettings.smtp_password = (document.getElementById('cfgSmtpPass').value || 'rxqoyzaotbdjfsin').replace(/\s+/g, '').trim();
  }

  clientSettings.sms_enabled = document.getElementById('cfgSmsEnabled').checked;
  clientSettings.sms_to = document.getElementById('cfgSmsTo').value;

  clientSettings.discord_enabled = document.getElementById('cfgDiscordEnabled').checked;
  clientSettings.discord_webhook_url = document.getElementById('cfgDiscordUrl').value;

  try {
    localStorage.setItem('bdx_client_settings', JSON.stringify(clientSettings));
  } catch (err) {}

  if (!isStaticHosted) {
    try {
      const res = await fetch('/api/alerts/config', {
        method: 'POST',
        headers: { 
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${adminToken}`
        },
        body: JSON.stringify({ ...clientSettings, admin_password: DEFAULT_ADMIN_PASS })
      });
      if (res.status === 401 || res.status === 403) {
        promptAdminLogin("Admin authentication required.");
        return;
      }
      await fetch('/api/nexus/config', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${adminToken}`
        },
        body: JSON.stringify({ nexus_selling_premium_inr: nexusSellingPremiumInr })
      });
    } catch (e) {}
  }

  showToast('✅ Admin configuration saved successfully!', 'success');
  document.getElementById('settingsModal').classList.remove('active');
  loadConfig();
});

// Setup Bookmarklet Code
function setupBookmarklet() {
  const port = window.location.port || '8080';
  const script = `javascript:(function(){try{var text=document.body.innerText;var bdxMatch=text.match(/(?:BDX|Beldex)[^0-9]*([0-9]+(?:\\.[0-9]+)?)/i);var inrMatch=text.match(/(?:₹|INR|Rs)[^0-9]*([0-9]+(?:\\.[0-9]+)?)/i);var usdMatch=text.match(/(?:\\$|USDT|USD)[^0-9]*([0-9]+(?:\\.[0-9]+)?)/i);var rate_usd=usdMatch?parseFloat(usdMatch[1]):null;var rate_inr=inrMatch?parseFloat(inrMatch[1]):null;if(!rate_usd&&!rate_inr&&bdxMatch){rate_usd=parseFloat(bdxMatch[1]);}if(!rate_usd&&!rate_inr){var promptRate=prompt("Enter current Beldex INR rate seen on Nexus:","7.00");if(promptRate)rate_inr=parseFloat(promptRate);}fetch('http://localhost:${port}/api/nexus/sync',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({rate_usd:rate_usd,rate_inr:rate_inr,note:'Nexus Browser Tab ('+window.location.host+')'})}).then(r=>r.json()).then(data=>{alert('✅ Beldex Rate successfully synced to Sentrix Dashboard!\\nRate: ₹'+(rate_inr?rate_inr:(rate_usd*${liveUsdInr.toFixed(2)}).toFixed(2)));}).catch(err=>{alert('❌ Could not connect to Sentrix (http://localhost:${port}).\\nMake sure the app is running!');});}catch(e){alert('Error running bookmarklet: '+e.message);}})();`;

  const anchor = document.getElementById('bookmarkletAnchor');
  if (anchor) anchor.setAttribute('href', script);

  const copyBtn = document.getElementById('btnCopyBookmarklet');
  if (copyBtn) {
    copyBtn.addEventListener('click', () => {
      navigator.clipboard.writeText(script);
      showToast('📋 Bookmarklet JavaScript copied to clipboard!', 'success');
    });
  }
}

// Initial Boot
document.addEventListener('DOMContentLoaded', () => {
  initChart();
  switchMainView('nexus');
  checkAdminSession();
  connectWebSocket();
  loadConfig();
  loadAlertsHistory();
  setupBookmarklet();

  if ("Notification" in window && Notification.permission === "default") {
    Notification.requestPermission();
  }

  // --------------------------------------------------------------------------
  // 2-MINUTE UPDATE CADENCE & LIVE COUNTDOWN TIMER (Update 2m once = 120s)
  // --------------------------------------------------------------------------
  const UPDATE_CADENCE_SECONDS = 120; // 2 minutes
  let secondsUntilNextUpdate = UPDATE_CADENCE_SECONDS;

  function formatCountdown(sec) {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`;
  }

  function updateCountdownUI() {
    const timerElem = document.getElementById('countdownTimer');
    if (timerElem) {
      timerElem.textContent = formatCountdown(secondsUntilNextUpdate);
    }
  }

  async function execute10mUpdateCycle() {
    secondsUntilNextUpdate = UPDATE_CADENCE_SECONDS;
    updateCountdownUI();
    const scanIcon = document.getElementById('scanIcon');
    if (scanIcon) scanIcon.classList.add('fa-spin');

    try {
      if (isStaticHosted) {
        await fetchDirectMarket();
      } else {
        const res = await fetch('/api/rates/scan-now', { method: 'POST' });
        if (!res.ok) {
          await fetchDirectMarket();
        }
      }
      showToast('🔄 2-minute rate update completed!', 'info');
    } catch (e) {
      await fetchDirectMarket();
    } finally {
      if (scanIcon) setTimeout(() => scanIcon.classList.remove('fa-spin'), 600);
    }
  }

  // Initial load
  if (isStaticHosted) {
    fetchDirectMarket();
  } else {
    fetch('/api/rates/current')
      .then(r => r.json())
      .then(d => updateHeroDisplay(d))
      .catch(() => {
        fetchDirectMarket();
      });
    fetch('/api/rates/history?hours=24&source=composite')
      .then(r => r.json())
      .then(d => {
        if (d && Array.isArray(d.ticks) && d.ticks.length > 0) {
          chartHistoryData = d.ticks;
          renderChartData();
        }
      })
      .catch(() => {});
  }
  updateCountdownUI();

  // Chart Timeframe Switchers & Currency Toggle
  const tfButtons = [
    { id: 'chartTf1h', hours: 1 },
    { id: 'chartTf6h', hours: 6 },
    { id: 'chartTf24h', hours: 24 }
  ];
  tfButtons.forEach(({ id, hours }) => {
    const el = document.getElementById(id);
    if (!el) return;
    el.addEventListener('click', () => {
      activeTimeframe = hours;
      tfButtons.forEach(b => {
        const btn = document.getElementById(b.id);
        if (btn) {
          btn.className = b.hours === hours
            ? 'px-2.5 py-1 rounded bg-[#00db09] text-[#040805] font-bold'
            : 'px-2.5 py-1 rounded text-[#8c9c91] hover:text-white';
        }
      });
      renderChartData();
    });
  });

  const btnCurToggle = document.getElementById('btnCurrencyToggle');
  if (btnCurToggle) {
    btnCurToggle.addEventListener('click', () => {
      currentCurrency = currentCurrency === 'INR' ? 'USD' : 'INR';
      const txt = document.getElementById('curToggleText');
      if (txt) txt.textContent = currentCurrency === 'INR' ? 'INR (₹)' : 'USD ($)';
      renderChartData();
    });
  }

  // 1-second interval ticker for countdown
  setInterval(() => {
    secondsUntilNextUpdate--;
    if (secondsUntilNextUpdate <= 0) {
      execute10mUpdateCycle();
    } else {
      updateCountdownUI();
    }
  }, 1000);

  // Audio Toggle
  document.getElementById('btnAudioToggle').addEventListener('click', () => {
    audioAlertEnabled = !audioAlertEnabled;
    const icon = document.getElementById('audioIcon');
    const text = document.getElementById('audioText');
    if (audioAlertEnabled) {
      icon.className = 'fa-solid fa-volume-high text-emerald-400';
      text.textContent = 'Sound Alert On';
      initAudio();
      playAlertChime();
    } else {
      icon.className = 'fa-solid fa-volume-xmark text-slate-500';
      text.textContent = 'Sound Alert Off';
    }
  });

  // Force Scan (Resets 10m countdown)
  document.getElementById('btnScanNow').addEventListener('click', async () => {
    secondsUntilNextUpdate = UPDATE_CADENCE_SECONDS;
    updateCountdownUI();
    const icon = document.getElementById('scanIcon');
    icon.classList.add('fa-spin');
    try {
      if (isStaticHosted) {
        await fetchDirectMarket();
        showToast('🔄 Live scan complete! INR prices updated directly from exchanges.', 'success');
      } else {
        const res = await fetch('/api/rates/scan-now', { method: 'POST' });
        if (res.ok) {
          const payload = await res.json();
          if (payload.result && payload.result.analysis) {
            updateHeroDisplay(payload.result.analysis);
          }
          const hRes = await fetch('/api/rates/history?hours=24&source=composite');
          if (hRes.ok) {
            const hData = await hRes.json();
            if (hData && Array.isArray(hData.ticks) && hData.ticks.length > 0) {
              chartHistoryData = hData.ticks;
              renderChartData();
            }
          }
          showToast('🔄 Live scan complete! INR prices updated.', 'success');
        } else {
          await fetchDirectMarket();
          showToast('🔄 Live scan complete via direct market feed.', 'success');
        }
      }
    } catch (e) {
      await fetchDirectMarket();
      showToast('🔄 Live scan complete via direct market feed.', 'success');
    } finally {
      setTimeout(() => icon.classList.remove('fa-spin'), 600);
    }
  });

  // Holdings Input
  document.getElementById('calcHoldingsInput').addEventListener('input', () => {
    if (latestAnalysis) {
      updateSellingLadder(latestAnalysis.current_price_inr, latestAnalysis.current_price_usd);
    }
  });

  // -------------------------------------------------------------
  // ADMIN AUTHENTICATION MODAL & LOGOUT
  // -------------------------------------------------------------
  const adminModal = document.getElementById('adminLoginModal');
  const openAdminModal = () => {
    document.getElementById('adminLoginError').classList.add('hidden');
    adminModal.classList.add('active');
  };
  const closeAdminModal = () => adminModal.classList.remove('active');

  document.getElementById('btnAdminLoginToggle').addEventListener('click', () => {
    if (isAdmin) {
      // Logout
      isAdmin = false;
      adminUsername = null;
      adminToken = null;
      localStorage.removeItem('beldex_admin_token');
      localStorage.removeItem('beldex_admin_username');
      updateAdminUI();
      showToast('Administrator logged out. Dashboard is in view mode.', 'info');
    } else {
      openAdminModal();
    }
  });

  const quickLogoutBtn = document.getElementById('btnQuickLogout');
  if (quickLogoutBtn) {
    quickLogoutBtn.addEventListener('click', () => {
      isAdmin = false;
      adminUsername = null;
      adminToken = null;
      localStorage.removeItem('beldex_admin_token');
      localStorage.removeItem('beldex_admin_username');
      updateAdminUI();
      showToast('Administrator logged out.', 'info');
    });
  }

  document.getElementById('btnCloseAdminModal').addEventListener('click', closeAdminModal);

  // Admin Login Form Submit
  document.getElementById('adminLoginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const userVal = document.getElementById('adminUsernameInput').value.trim();
    const passVal = document.getElementById('adminPasswordInput').value.trim();
    const errBox = document.getElementById('adminLoginError');
    errBox.classList.add('hidden');

    if (isStaticHosted) {
      const ok = await verifyStaticAdminCredentials(userVal, passVal);
      if (ok) {
        isAdmin = true;
        adminUsername = userVal;
        adminToken = 'admin_session_' + Date.now();
        localStorage.setItem('beldex_admin_token', adminToken);
        localStorage.setItem('beldex_admin_username', adminUsername);
        updateAdminUI();
        closeAdminModal();
        playAlertChime();
        showToast(`Administrator ${adminUsername} authenticated! Full access granted.`, 'success');
      } else {
        errBox.textContent = 'Invalid username or password. Access restricted to authorized Sentrix admins.';
        errBox.classList.remove('hidden');
      }
      return;
    }

    // Full-stack backend login
    try {
      const res = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username: userVal, password: passVal })
      });
      const data = await res.json();
      if (res.ok && data.token) {
        isAdmin = true;
        adminUsername = data.username || userVal;
        adminToken = data.token;
        localStorage.setItem('beldex_admin_token', adminToken);
        localStorage.setItem('beldex_admin_username', adminUsername);
        updateAdminUI();
        closeAdminModal();
        playAlertChime();
        showToast(`Administrator ${adminUsername} authenticated! Full access granted.`, 'success');
      } else {
        errBox.textContent = data.detail || 'Authentication failed. Check credentials.';
        errBox.classList.remove('hidden');
      }
    } catch (err) {
      const ok = await verifyStaticAdminCredentials(userVal, passVal);
      if (ok) {
        isAdmin = true;
        adminUsername = userVal;
        adminToken = 'admin_session_' + Date.now();
        localStorage.setItem('beldex_admin_token', adminToken);
        localStorage.setItem('beldex_admin_username', adminUsername);
        updateAdminUI();
        closeAdminModal();
        playAlertChime();
        showToast(`Admin ${adminUsername} authenticated locally.`, 'success');
      } else {
        errBox.textContent = 'Invalid credentials or backend offline.';
        errBox.classList.remove('hidden');
      }
    }
  });

  // Settings Button (Admin Protected)
  document.getElementById('btnOpenSettings').addEventListener('click', () => {
    if (!isAdmin) {
      promptAdminLogin("Alert configuration and Sentrix settings are restricted to Admin alone.");
      return;
    }
    document.getElementById('settingsModal').classList.add('active');
  });
  document.getElementById('btnCloseSettings').addEventListener('click', () => {
    document.getElementById('settingsModal').classList.remove('active');
  });
  document.getElementById('btnCancelSettings').addEventListener('click', () => {
    document.getElementById('settingsModal').classList.remove('active');
  });

  // Nexus Modal
  const openNexus = () => document.getElementById('nexusModal').classList.add('active');
  document.getElementById('btnOpenNexusModal').addEventListener('click', openNexus);
  document.getElementById('btnQuickNexusSync').addEventListener('click', openNexus);
  const btnManual = document.getElementById('btnManualRate');
  if (btnManual) {
    btnManual.addEventListener('click', () => {
      if (!isAdmin) {
        promptAdminLogin("Overriding nexus rates manually is restricted to Administrator.");
        return;
      }
      openNexus();
    });
  }
  document.getElementById('btnCloseNexusModal').addEventListener('click', () => {
    document.getElementById('nexusModal').classList.remove('active');
  });

  // Manual Rate Submit (Admin Protected)
  document.getElementById('btnSubmitManualRate').addEventListener('click', async () => {
    if (!isAdmin) {
      promptAdminLogin("Only Administrator can override rates manually.");
      return;
    }
    const val = parseFloat(document.getElementById('modalManualRateInput').value);
    if (!val || val <= 0) return;
    const isUsd = val < 2.0;
    const rInr = isUsd ? (val * liveUsdInr) : val;
    const rUsd = isUsd ? val : (val / liveUsdInr);

    latestNexusState.rate_inr = rInr;
    latestNexusState.rate_usd = rUsd;
    latestNexusState.status = 'manual_override';
    latestNexusState.sync_method = 'manual';
    latestNexusState.last_sync_timestamp = Date.now() / 1000;
    latestNexusState.status_detail = `Manual rate configured at ${new Date().toLocaleTimeString()}`;

    if (latestAnalysis) {
      latestNexusState.premium_pct_vs_market = ((rInr - latestAnalysis.current_price_inr) / latestAnalysis.current_price_inr) * 100.0;
    }
    updateNexusDisplay(latestNexusState);

    if (!isStaticHosted) {
      try {
        await fetch('/api/nexus/manual-rate', {
          method: 'POST',
          headers: { 
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${adminToken}`
          },
          body: JSON.stringify({ rate_inr: rInr, rate_usd: rUsd })
        });
      } catch (e) {}
    }

    showToast('✅ Nexus INR rate updated by Admin!', 'success');
    document.getElementById('nexusModal').classList.remove('active');
  });

  // Simulation Modal (Admin Protected)
  document.getElementById('btnOpenSimulate').addEventListener('click', () => {
    if (!isAdmin) {
      promptAdminLogin("Simulating price surges is restricted to Administrator.");
      return;
    }
    document.getElementById('simulateModal').classList.add('active');
  });
  document.getElementById('btnCloseSimulateModal').addEventListener('click', () => {
    document.getElementById('simulateModal').classList.remove('active');
  });

  document.querySelectorAll('.sim-pct-btn').forEach(b => {
    b.addEventListener('click', () => {
      document.querySelectorAll('.sim-pct-btn').forEach(btn => btn.classList.remove('active', 'border-emerald-500'));
      b.classList.add('active', 'border-emerald-500');
      document.getElementById('simCustomPct').value = b.dataset.pct;
    });
  });

  // Execute Simulation (Admin Protected)
  document.getElementById('btnExecuteSimulation').addEventListener('click', async () => {
    if (!isAdmin) {
      promptAdminLogin("Only Administrator can trigger simulations.");
      return;
    }
    const pct = parseFloat(document.getElementById('simCustomPct').value) || 5.0;
    const trigger = document.getElementById('simTriggerAlertsCheck').checked;
    initAudio();

    if (isStaticHosted || !ws || ws.readyState !== WebSocket.OPEN) {
      const baseInr = latestAnalysis ? latestAnalysis.current_price_inr : 6.32;
      const baseUsd = latestAnalysis ? latestAnalysis.current_price_usd : (baseInr / liveUsdInr);
      const newInr = baseInr * (1.0 + (pct / 100.0));
      const newUsd = baseUsd * (1.0 + (pct / 100.0));
      const holdings = clientSettings.user_holdings_bdx || 10000;

      const simAnalysis = {
        current_price_usd: newUsd,
        current_price_inr: newInr,
        timestamp: Date.now() / 1000,
        source: 'simulation',
        price_30m_usd: baseUsd,
        price_30m_inr: baseInr,
        diff_30m_usd: newUsd - baseUsd,
        diff_30m_inr: newInr - baseInr,
        diff_30m_pct: pct,
        is_high_demand_surge: true,
        is_target_sell_reached: false,
        alert_reasons: [`Simulated 30-Minute Price Surge: +${pct.toFixed(1)}% (+₹${(newInr - baseInr).toFixed(2)})`],
        demand_level: pct >= 10 ? "EXTREME SURGE" : "HIGH DEMAND",
        recommendation: "STRONG SELL OPPORTUNITY (Spike Detected)",
        holdings_bdx: holdings,
        portfolio_value_usd: newUsd * holdings,
        portfolio_value_inr: newInr * holdings,
        profit_gain_30m_usd: (newUsd - baseUsd) * holdings,
        profit_gain_30m_inr: (newInr - baseInr) * holdings
      };

      playAlertChime();
      showToast(`🔥 Simulated +${pct}% 30m INR Surge! Alerts dispatched.`, 'success');
      document.getElementById('simulateModal').classList.remove('active');
      updateHeroDisplay(simAnalysis);

      chartHistoryData.push({
        timestamp: Date.now() / 1000,
        price_usd: newUsd,
        price_inr: newInr
      });
      renderChartData();

      if (trigger) {
        dispatchClientAlerts(simAnalysis);
      }
      return;
    }

    // Local Backend Mode
    try {
      const res = await fetch('/api/rates/simulate-surge', {
        method: 'POST',
        headers: { 
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${adminToken}`
        },
        body: JSON.stringify({ surge_percent: pct, trigger_alerts: trigger })
      });
      if (res.status === 401 || res.status === 403) {
        promptAdminLogin("Admin session required to execute simulation.");
        return;
      }
      const data = await res.json();
      if (data.status === 'simulation_complete') {
        playAlertChime();
        showToast(`🔥 Simulated +${pct}% 30m INR Surge! Alerts triggered.`, 'success');
        document.getElementById('simulateModal').classList.remove('active');
        if (data.analysis) updateHeroDisplay(data.analysis);
        loadAlertsHistory();
      }
    } catch (e) {
      showToast('Simulation failed: ' + e.message, 'error');
    }
  });

  // -------------------------------------------------------------
  // Dedicated Nexus Menu & Navigation Tab Handlers
  // -------------------------------------------------------------
  const btnOpenNexusMenu = document.getElementById('btnOpenNexusMenu');
  if (btnOpenNexusMenu) {
    btnOpenNexusMenu.addEventListener('click', () => switchMainView('nexus'));
  }

  const btnCardOpenNexusMenu = document.getElementById('btnCardOpenNexusMenu');
  if (btnCardOpenNexusMenu) {
    btnCardOpenNexusMenu.addEventListener('click', () => switchMainView('nexus'));
  }

  const btnHeroOpenNexus = document.getElementById('btnHeroOpenNexus');
  if (btnHeroOpenNexus) {
    btnHeroOpenNexus.addEventListener('click', () => switchMainView('nexus'));
  }

  const btnBackToDashboard = document.getElementById('btnBackToDashboard');
  if (btnBackToDashboard) {
    btnBackToDashboard.addEventListener('click', () => switchMainView('dashboard'));
  }

  const navTabDashboard = document.getElementById('navTabDashboard');
  if (navTabDashboard) {
    navTabDashboard.addEventListener('click', () => {
      switchMainView('dashboard');
      const lTab = document.getElementById('navTabTargetLadder');
      if (lTab) {
        lTab.classList.remove('active');
        lTab.setAttribute('aria-selected', 'false');
      }
      navTabDashboard.setAttribute('aria-selected', 'true');
    });
  }

  const navTabNexusMenu = document.getElementById('navTabNexusMenu');
  if (navTabNexusMenu) {
    navTabNexusMenu.addEventListener('click', () => {
      switchMainView('nexus');
      const lTab = document.getElementById('navTabTargetLadder');
      if (lTab) {
        lTab.classList.remove('active');
        lTab.setAttribute('aria-selected', 'false');
      }
      navTabNexusMenu.setAttribute('aria-selected', 'true');
    });
  }

  const navTabLadder = document.getElementById('navTabTargetLadder');
  if (navTabLadder) {
    navTabLadder.addEventListener('click', () => {
      switchMainView('dashboard');
      if (navTabDashboard) {
        navTabDashboard.classList.remove('active');
        navTabDashboard.setAttribute('aria-selected', 'false');
      }
      navTabLadder.classList.add('active');
      navTabLadder.setAttribute('aria-selected', 'true');
      const ladderElem = document.getElementById('targetLadderSection') || document.getElementById('calcHoldingsInput');
      if (ladderElem) ladderElem.scrollIntoView({ behavior: 'smooth', block: 'center' });
    });
  }

  // SwapSpace Hero Rate Mode Toggle (Floating +45p vs Fixed Peak Target)
  window.sentrixSwapMode = window.sentrixSwapMode || 'floating';
  const btnModeFloating = document.getElementById('btnModeFloating');
  const btnModeFixed = document.getElementById('btnModeFixed');
  const applySwapModeButtons = () => {
    if (!btnModeFloating || !btnModeFixed) return;
    if (window.sentrixSwapMode === 'floating') {
      btnModeFloating.className = 'px-3 py-1.5 rounded-lg text-xs font-bold bg-[#00db09] text-[#040805] transition';
      btnModeFixed.className = 'px-3 py-1.5 rounded-lg text-xs font-semibold text-[#8c9c91] hover:text-white transition';
    } else {
      btnModeFixed.className = 'px-3 py-1.5 rounded-lg text-xs font-bold bg-[#00db09] text-[#040805] transition';
      btnModeFloating.className = 'px-3 py-1.5 rounded-lg text-xs font-semibold text-[#8c9c91] hover:text-white transition';
    }
    syncSwapSpaceHero();
  };
  if (btnModeFloating) {
    btnModeFloating.addEventListener('click', () => {
      window.sentrixSwapMode = 'floating';
      applySwapModeButtons();
    });
  }
  if (btnModeFixed) {
    btnModeFixed.addEventListener('click', () => {
      window.sentrixSwapMode = 'fixed';
      applySwapModeButtons();
    });
  }

  // SwapSpace Dual-Leg Converter Two-Way Synchronization
  const swapSellInput = document.getElementById('swapSellInput');
  const nexusCalcInput = document.getElementById('nexusCalcHoldingsInput');

  const propagateHoldings = (rawVal, sourceEl) => {
    const qty = parseHoldingsInput(rawVal, 0);
    if (typeof clientSettings !== 'undefined') {
      clientSettings.user_holdings_bdx = qty;
      clientSettings._userEditedQty = true;
    }
    syncPresetChipHighlights(qty);
    calculateNexusReturns();
    syncSwapSpaceHero(sourceEl);
    if (typeof latestAnalysis !== 'undefined' && latestAnalysis) {
      updateSellingLadder(latestAnalysis.current_price_inr, latestAnalysis.current_price_usd);
    }
  };

  if (swapSellInput) {
    swapSellInput.addEventListener('input', () => propagateHoldings(swapSellInput.value, swapSellInput));
  }
  document.querySelectorAll('.btn-swap-preset').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.btn-swap-preset').forEach(b => {
        b.className = 'btn-swap-preset px-2 py-0.5 rounded bg-[#060807] hover:bg-[#141b16] border border-white/10 text-[10px] font-mono text-[#c9d4cc] transition';
      });
      btn.className = 'btn-swap-preset px-2 py-0.5 rounded bg-[#060807] hover:bg-[#141b16] border border-[#00db09]/45 text-[10px] font-mono text-[#00db09] transition';
      if (swapSellInput) swapSellInput.value = btn.dataset.swapAmount;
      propagateHoldings(btn.dataset.swapAmount, swapSellInput);
    });
  });

  // Nexus Calculator Input Handler
  if (nexusCalcInput) {
    nexusCalcInput.addEventListener('input', () => {
      propagateHoldings(nexusCalcInput.value, nexusCalcInput);
    });
  }

  // Calculator Preset Buttons
  document.querySelectorAll('.btn-calc-preset').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.btn-calc-preset').forEach(b => {
        b.className = 'btn-calc-preset px-2 py-0.5 rounded bg-[#060807] hover:bg-[#141b16] border border-white/10 text-[10px] font-mono text-[#c9d4cc] transition';
      });
      btn.className = 'btn-calc-preset px-2 py-0.5 rounded bg-[#00db09]/15 border border-[#00db09]/45 text-[10px] font-mono text-[#00db09] font-bold transition';
      if (nexusCalcInput) {
        nexusCalcInput.value = btn.dataset.amount;
        propagateHoldings(btn.dataset.amount, nexusCalcInput);
      }
    });
  });

  // Copy Nexus Selling Price
  const btnCopyNexusPrice = document.getElementById('btnCopyNexusPrice');
  if (btnCopyNexusPrice) {
    btnCopyNexusPrice.addEventListener('click', () => {
      const actualInr = latestAnalysis ? latestAnalysis.current_price_inr : 6.66;
      const sellingInr = (actualInr + nexusSellingPremiumInr).toFixed(4);
      navigator.clipboard.writeText(`₹${sellingInr}`);
      showToast(`Copied Nexus Selling Price (₹${sellingInr}) to clipboard!`, 'success');
    });
  }

  // Open Bookmarklet from Nexus Menu
  const btnOpenBmFromMenu = document.getElementById('btnOpenNexusBookmarkletFromMenu');
  if (btnOpenBmFromMenu) {
    btnOpenBmFromMenu.addEventListener('click', openNexus);
  }

  // Edit Nexus Premium (Admin Only)
  const btnAdminEditNexusPremium = document.getElementById('btnAdminEditNexusPremium');
  if (btnAdminEditNexusPremium) {
    btnAdminEditNexusPremium.addEventListener('click', async () => {
      if (!isAdmin) {
        promptAdminLogin("Editing the Nexus Selling Premium is restricted to Administrator.");
        return;
      }
      const newPrem = prompt("Enter new Nexus selling premium in INR / paise (Default: 0.45 for 45 paise):", nexusSellingPremiumInr.toString());
      if (newPrem !== null) {
        const val = parseFloat(newPrem);
        if (!isNaN(val) && val >= 0) {
          nexusSellingPremiumInr = val;
          try { localStorage.setItem('sentrix_nexus_premium_inr', val.toString()); } catch (e) {}
          if (latestNexusState) latestNexusState.sync_method = 'formula';
          updateNexusMenuUI();
          syncSwapSpaceHero();
          showToast(`✅ Nexus premium updated to ₹${val.toFixed(2)} (+${(val*100).toFixed(0)} paise)`, 'success');
          if (!isStaticHosted && adminToken) {
            try {
              await fetch('/api/nexus/config', {
                method: 'POST',
                headers: {
                  'Content-Type': 'application/json',
                  'Authorization': `Bearer ${adminToken}`
                },
                body: JSON.stringify({ nexus_selling_premium_inr: val })
              });
            } catch (e) {}
          }
        }
      }
    });
  }

  // Theme Toggle (Light / Dark Mode via meta[name="color-scheme"])
  const btnThemeToggle = document.getElementById('btnThemeToggle');
  const colorSchemeMeta = document.querySelector('meta[name="color-scheme"]');
  const darkMedia = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null;

  if (btnThemeToggle && colorSchemeMeta) {
    btnThemeToggle.addEventListener('click', () => {
      const target = isRenderedDarkScheme() ? 'light' : 'dark';
      const systemPrefersDark = darkMedia ? darkMedia.matches : true;
      const matchesSystem = (target === 'dark') === systemPrefersDark;
      try {
        if (matchesSystem) {
          localStorage.removeItem('color-scheme');
          colorSchemeMeta.content = 'light dark';
        } else {
          localStorage.setItem('color-scheme', target);
          colorSchemeMeta.content = target;
        }
      } catch (e) {
        colorSchemeMeta.content = matchesSystem ? 'light dark' : target;
      }
      applyChartThemeColors();
      showToast(`Switched to ${target === 'dark' ? 'Dark' : 'Light'} Mode`, 'info');
    });
  }

  window.addEventListener('storage', (e) => {
    if (e.key === 'color-scheme' && colorSchemeMeta) {
      const val = e.newValue;
      colorSchemeMeta.content = (val === 'light' || val === 'dark') ? val : 'light dark';
      applyChartThemeColors();
    }
  });

  if (darkMedia && typeof darkMedia.addEventListener === 'function') {
    darkMedia.addEventListener('change', () => applyChartThemeColors());
  }

  applyChartThemeColors();

  // Native Android APK Share & Cloud Download Dialog
  const apkDialog = document.getElementById('apkDownloadDialog');
  const btnOpenApkModal = document.getElementById('btnOpenApkModal');
  const btnCopyApkLink = document.getElementById('btnCopyApkLink');
  const apkReleaseUrl = 'https://github.com/Nishanth2312/beldex-nexus-rate-sentinel/releases/latest/download/sentrix-beldex-android.apk';

  if (btnOpenApkModal && apkDialog) {
    btnOpenApkModal.addEventListener('click', () => {
      if (typeof apkDialog.showModal === 'function') {
        apkDialog.showModal();
      } else {
        window.open(apkReleaseUrl, '_blank', 'noopener');
      }
    });

    apkDialog.addEventListener('close', () => {
      apkDialog.returnValue = '';
    });

    if (!('closedBy' in HTMLDialogElement.prototype)) {
      const outsideDialog = (e, dlg) => {
        const r = dlg.getBoundingClientRect();
        return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
      };
      let pressedOutside = false;
      apkDialog.addEventListener('pointerdown', (e) => {
        pressedOutside = outsideDialog(e, apkDialog);
      });
      apkDialog.addEventListener('pointerup', (e) => {
        if (pressedOutside && outsideDialog(e, apkDialog)) apkDialog.close();
      });
    }
  }

  if (btnCopyApkLink) {
    btnCopyApkLink.addEventListener('click', async () => {
      try {
        await navigator.clipboard.writeText(apkReleaseUrl);
        showToast('Android APK GitHub link copied — send it to your other mobile!', 'success');
      } catch (e) {
        showToast(apkReleaseUrl, 'info');
      }
    });
  }
});

// Sync SwapSpace Dual-Leg Converter & Ranked Exchange Offers
function syncSwapSpaceHero(sourceEl) {
  if (!latestAnalysis) return;
  const swapSellEl = document.getElementById('swapSellInput');
  const calcEl = document.getElementById('calcHoldingsInput');
  const nexusCalcEl = document.getElementById('nexusCalcHoldingsInput');

  let rawHoldings;
  if (sourceEl) {
    rawHoldings = parseHoldingsInput(sourceEl.value, 0);
  } else if (calcEl && document.activeElement === calcEl) {
    rawHoldings = parseHoldingsInput(calcEl.value, 0);
  } else if (nexusCalcEl && document.activeElement === nexusCalcEl) {
    rawHoldings = parseHoldingsInput(nexusCalcEl.value, 0);
  } else if (swapSellEl && document.activeElement === swapSellEl) {
    rawHoldings = parseHoldingsInput(swapSellEl.value, 0);
  } else if (typeof clientSettings !== 'undefined' && clientSettings._userEditedQty) {
    rawHoldings = parseHoldingsInput(clientSettings.user_holdings_bdx, 0);
  } else if (nexusCalcEl) {
    rawHoldings = parseHoldingsInput(nexusCalcEl.value, 10000);
  } else if (swapSellEl) {
    rawHoldings = parseHoldingsInput(swapSellEl.value, 10000);
  } else if (calcEl) {
    rawHoldings = parseHoldingsInput(calcEl.value, 10000);
  } else if (typeof clientSettings !== 'undefined' && clientSettings.user_holdings_bdx != null) {
    rawHoldings = parseHoldingsInput(clientSettings.user_holdings_bdx, 10000);
  } else {
    rawHoldings = 10000;
  }
  const holdings = Math.max(0, Number.isFinite(rawHoldings) ? rawHoldings : 10000);
  syncPresetChipHighlights(holdings);

  [swapSellEl, calcEl, nexusCalcEl].forEach(el => {
    if (el && el !== sourceEl && document.activeElement !== el) {
      const currentParsed = parseHoldingsInput(el.value, -1);
      if (currentParsed !== holdings || (holdings === 0 && el.value !== '0')) {
        el.value = holdings;
      }
    }
  });

  const heroQtyEl = document.getElementById('heroHoldingsAmount');
  if (heroQtyEl) {
    heroQtyEl.textContent = `${holdings.toLocaleString('en-IN')} BDX`;
  }

  const eff = getEffectiveNexusValues();
  const curInr = eff.actualInr;
  const prem = eff.effectiveMarginInr;
  const targetPeakInr = (typeof clientSettings !== 'undefined' && clientSettings.target_sell_price_inr)
    ? parseFloat(clientSettings.target_sell_price_inr)
    : ((typeof clientSettings !== 'undefined' && clientSettings.target_high_price_inr)
      ? parseFloat(clientSettings.target_high_price_inr)
      : 7.50);

  const isFixed = window.sentrixSwapMode === 'fixed';
  const effectivePerBdx = isFixed ? targetPeakInr : eff.sellingInr;

  const hintEl = document.getElementById('swapRateTypeHint');
  if (hintEl) {
    const premSign = prem >= 0 ? '+ ₹' : '- ₹';
    hintEl.textContent = isFixed
      ? `1 BDX = Peak Target ₹${targetPeakInr.toFixed(2)}`
      : `1 BDX = Actual ${premSign}${Math.abs(prem).toFixed(2)}`;
  }

  const receiveEl = document.getElementById('swapReceiveInr');
  if (receiveEl) {
    receiveEl.textContent = `₹${Math.round(effectivePerBdx * holdings).toLocaleString('en-IN')}`;
  }

  const globalInrEl = document.getElementById('offerGlobalInr');
  if (globalInrEl) {
    globalInrEl.textContent = `₹${formatPrice(curInr, 2)}`;
  }

  const indiaRate = parseFloat(latestAnalysis.indian_exchange_inr) || curInr;
  const indInrEl = document.getElementById('offerIndiaInr');
  const indPayoutEl = document.getElementById('offerIndiaPayoutInr');
  if (indInrEl) indInrEl.textContent = `₹${formatPrice(indiaRate, 2)}`;
  if (indPayoutEl) indPayoutEl.textContent = `₹${Math.round(indiaRate * holdings).toLocaleString('en-IN')}`;
}
