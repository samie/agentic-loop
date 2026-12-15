// Keeps the newest part of the timeline in view while it grows, the way a chat does.
// One owner for all scrolling: cards and streamed text never scroll the page themselves.
// It follows only while the reader is at the bottom; scrolling up to read stops it,
// and coming back to the bottom (or asking a new question) starts it again.
window.timelineFollow = (timeline) => {
  if (timeline.followPin) return;

  const NEAR_BOTTOM = 120;   // px: closer than this counts as "at the bottom"
  const RETARGET = 40;       // px: don't restart a running scroll for less than this
  const USER_INPUT_MS = 400; // a scroll this soon after wheel/touch/key input is the reader's own

  const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');
  const root = document.scrollingElement;
  let pinned = true;
  let lastUserInput = 0;
  let scrollingTo = null; // target of our smooth scroll in flight
  let frame = 0;

  const distanceToBottom = () => root.scrollHeight - (root.scrollTop + window.innerHeight);
  const markUserInput = () => { lastUserInput = performance.now(); };
  for (const type of ['wheel', 'touchmove', 'keydown', 'pointerdown']) {
    window.addEventListener(type, markUserInput, { passive: true });
  }

  window.addEventListener('scroll', () => {
    if (performance.now() - lastUserInput > USER_INPUT_MS) return; // our own scroll
    scrollingTo = null;
    pinned = distanceToBottom() < NEAR_BOTTOM;
  }, { passive: true });
  window.addEventListener('scrollend', () => {
    scrollingTo = null;
    schedule(); // content may have grown while we were scrolling
  });

  // Streamed text boxes ([data-follow]) have a max height: keep their newest line in view too.
  const followInnerBoxes = () => {
    for (const box of timeline.querySelectorAll('[data-follow]')) {
      if (box.scrollHeight - box.scrollTop - box.clientHeight < 80) box.scrollTop = box.scrollHeight;
    }
  };

  const follow = () => {
    frame = 0;
    followInnerBoxes();
    if (!pinned) return;
    const target = root.scrollHeight - window.innerHeight;
    if (target - root.scrollTop < 2) return;
    if (scrollingTo !== null && Math.abs(target - scrollingTo) < RETARGET) return;
    scrollingTo = target;
    window.scrollTo({ top: target, behavior: reducedMotion.matches ? 'auto' : 'smooth' });
  };
  const schedule = () => {
    if (!frame) frame = requestAnimationFrame(follow);
  };

  new ResizeObserver(schedule).observe(timeline);
  new MutationObserver(schedule).observe(timeline, { childList: true, subtree: true, characterData: true });

  timeline.followPin = () => {
    pinned = true;
    schedule();
  };
};
