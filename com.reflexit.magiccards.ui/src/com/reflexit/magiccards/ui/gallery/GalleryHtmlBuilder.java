/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - proxy copies rendered greyed with a "Proxy" stamp
 *     Rémi Dutil (2026) - a selected card deep in the list is reached by loading pages in small steps (no freeze)
 *     Rémi Dutil (2026) - card images fall back to the "image not available"
 *                         picture (onerror + NOT_FOUND) when neither cached
 *                         nor downloadable.
 *     Rémi Dutil (2026) - Scryfall image guidelines: nothing is drawn on the
 *                         card image any more - count and "Proxy" become
 *                         badges in a row UNDER the image, a proxy gets a
 *                         dashed frame around it (no greyscale/fade), and the
 *                         selection ring moved outside the image.
 *     Rémi Dutil (2026) - removed unused private code and added serialVersionUID (warnings)
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *******************************************************************************/

package com.reflexit.magiccards.ui.gallery;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.IMagicCardPhysical;
import com.reflexit.magiccards.ui.utils.ImageCreator;

public final class GalleryHtmlBuilder {

	private GalleryHtmlBuilder() {
	}

	public static String buildHtml(Object input) {
		StringBuilder sb = new StringBuilder();

		sb.append("<!DOCTYPE html><html><head><meta charset='UTF-8'>");
		sb.append("<style>").append(GALLERY_CSS).append("</style>");
		sb.append("</head><body>");

		// Build the gallery HTML
		StringBuilder gallery = new StringBuilder();
		gallery.append("<div class='gallery'>");

		if (input instanceof Iterable<?>) {
			for (Object o : (Iterable<?>) input) {
				if (o instanceof IMagicCard) {
					appendCard(gallery, (IMagicCard) o);
				}
			}
		}

		gallery.append("</div>");

		// Insert the actual gallery HTML
		sb.append(gallery);

		sb.append("<script>").append(GALLERY_JS).append("</script>");
		sb.append("</body></html>");

		return sb.toString();
	}

	private static void appendCard(StringBuilder sb, IMagicCard card) {
		// Resolve ID
		String id = safe(card.getCardId());

		// Resolve image URL
		String url = "";
		try {
			java.net.URL u = com.reflexit.magiccards.core.sync.CardCache.getImageURL(card);
			if (u != null) {
				url = safe(u.toString());
			}
		} catch (Exception e) {
			// ignore: fallback to the "not available" picture
		}
		if (url.isEmpty()) // neither cached nor downloadable (e.g. no web)
			url = safe(ImageCreator.getInstance().getCardNotFoundImageURL());

		// Resolve count
		int count = (card instanceof IMagicCardPhysical) ? ((IMagicCardPhysical) card).getCount() : 0;
		boolean proxy = card instanceof com.reflexit.magiccards.core.model.MagicCardPhysical
				&& ((com.reflexit.magiccards.core.model.MagicCardPhysical) card).isProxy();

		// Build HTML
		sb.append("<div class='card").append(proxy ? " proxy" : "").append("' data-id='").append(id).append("'>");
		sb.append("<div class='card-inner'>");

		sb.append("<img src='").append(url).append("' loading='lazy'")
				.append(ImageCreator.getInstance().getCardNotFoundOnError()).append("/>");

		sb.append("</div>");
		// badges go UNDER the image, never on it (Scryfall image guidelines:
		// no stamps / overlays, don't cover the artist & copyright line)
		sb.append("<div class='badges'>");
		if (count > 1)
			sb.append("<span class='badge count-badge'>x").append(count).append("</span>");
		if (proxy)
			sb.append("<span class='badge proxy-badge'>Proxy</span>");
		sb.append("</div></div>");
	}

	private static String safe(Object s) {
		if (s == null)
			return "";
		return String.valueOf(s).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"",
				"&quot;");
	}

	public static String buildVirtualGalleryHtml(int totalCards) {
		return buildVirtualGalleryHtml(totalCards, null, -1);
	}

	public static String buildVirtualGalleryHtml(int totalCards, String selectId) {
		return buildVirtualGalleryHtml(totalCards, selectId, -1);
	}

	/**
	 * @param selectIndex the flat index of {@code selectId} in the current input
	 *                    ({@code -1} if unknown). Lets a programmatic reveal
	 *                    bulk-load straight to a deep card (e.g. card #1900 while
	 *                    the tree "All" node is selected) instead of giving up
	 *                    after a fixed number of 80-card pages.
	 */
	public static String buildVirtualGalleryHtml(int totalCards, String selectId, int selectIndex) {

		StringBuilder sb = new StringBuilder();

		sb.append("<!DOCTYPE html><html><head><meta charset='UTF-8'>");

		// Reuse your existing gallery CSS so the layout matches the old viewer
		sb.append("<style>").append(GALLERY_CSS).append("</style>");

		sb.append("</head><body>");

		// Same structure as your old gallery: a <div class='gallery'>
		sb.append("<div id='above' onclick='__showFromStart()' style='display:none;cursor:pointer;padding:6px 8px;"
				+ "background:#eef;font-family:sans-serif;font-size:12px;color:#224'></div>");
		sb.append("<div class='gallery' id='gallery'></div>");

		sb.append("<script>");
		sb.append("var NOT_FOUND='")
				.append(ImageCreator.getInstance().getCardNotFoundImageURL().replace("\\", "/").replace("'", "%27"))
				.append("';");

		// Paging state
		sb.append("window.totalCards=").append(totalCards).append(";");
		sb.append("var pageSize=80;");
		sb.append("var loadedUntil=0;");
		sb.append("var loadedFrom=0;");
		sb.append("var loading=false;");
		// timestamps used to swallow stray clicks while the view is still
		// streaming/reflowing after an auto-select move (a card slides under the
		// cursor and steals the selection - the gallery 'misclick race').
		sb.append("window.__renderedAt=Date.now();");
		sb.append("window.__lastLoadAt=0;");

		// Load a page of cards from Java
		sb.append("function loadNextPage(){");
		// not bound yet (WebKit, see __start below): bail out BEFORE setting
		// `loading`, or the exception would leave it stuck at true
		// ...and stop once everything is loaded (scrolling at the bottom kept
		// asking Java for an empty page)
		sb.append(" if(loading || typeof window.loadCardRange!=='function' || loadedUntil>=window.totalCards) return;");
		sb.append(" loading=true;");
		// try/finally: an exception here used to leave `loading` stuck at true,
		// after which nothing loaded any more and every click was ignored
		sb.append(" try{");
		sb.append("  var json=window.loadCardRange(loadedUntil,pageSize);");
		// percent-encoded by BrowserGalleryViewer.loadCardRange - see there why
		sb.append("  var cards=JSON.parse(decodeURIComponent(json));");
		sb.append("  appendCards(cards);");
		sb.append("  loadedUntil+=cards.length;");
		sb.append(" }catch(e){ jlog('loadNextPage failed at '+loadedUntil+': '+e+' json='+(typeof json)+' '+(json?String(json).length:0)); }");
		sb.append(" finally{ loading=false; window.__lastLoadAt=Date.now(); }");
		sb.append("}");

		// Append cards using the SAME DOM structure as your old appendCard()
		sb.append("function appendCards(cards){");
		sb.append(" var gallery=document.getElementById('gallery');");
		sb.append(" for(var i=0;i<cards.length;i++){");
		sb.append("  var c=cards[i];");

		// <div class='card' data-id='...'>
		sb.append("  var card=document.createElement('div');");
		sb.append("  card.className = c.proxy ? 'card proxy' : 'card';");
		sb.append("  card.setAttribute('data-id', c.id);");

		// <div class='card-inner'>
		sb.append("  var inner=document.createElement('div');");
		sb.append("  inner.className='card-inner';");

		// <img src='...'>
		sb.append("  var img=document.createElement('img');");
		// image not cached and not downloadable (e.g. no web) -> "not available"
		sb.append("  img.onerror=function(){this.onerror=null;if(NOT_FOUND)this.src=NOT_FOUND;};");
		sb.append("  img.src=c.image||NOT_FOUND;");
		sb.append("  img.loading='lazy';");
		sb.append("  inner.appendChild(img);");


		// Count badge (only if count > 1)
		// Badges row UNDER the image, never on it (Scryfall image guidelines:
		// no stamps / overlays, don't cover the artist & copyright line)
		sb.append("  var badges=document.createElement('div');");
		sb.append("  badges.className='badges';");
		sb.append("  if(c.count && c.count > 1){");
		sb.append("    var badge=document.createElement('span');");
		sb.append("    badge.className='badge count-badge';");
		sb.append("    badge.textContent='x' + c.count;");
		sb.append("    badges.appendChild(badge);");
		sb.append("  }");
		sb.append("  if(c.proxy){");
		sb.append("    var pm=document.createElement('span');");
		sb.append("    pm.className='badge proxy-badge';");
		sb.append("    pm.textContent='Proxy';");
		sb.append("    badges.appendChild(pm);");
		sb.append("  }");

		// Close structure
		sb.append("  card.appendChild(inner);");
		sb.append("  card.appendChild(badges);");
		sb.append("  gallery.appendChild(card);");
		sb.append(" }");
		// NB: do NOT call __applySelect() here - it drives its own synchronous
		// page loading and calling it mid-loadNextPage recurses.
		sb.append("}");

		// Programmatic selection (Java -> JS): mark + scroll to a card by id.
		// Bounded page loading so it can't runaway-load the whole virtual list.
		// __wantSelect may be pre-seeded so the selection is part of THIS render.
		sb.append("window.__selectedId=null;"); // what is currently highlighted (idempotency)
		if (selectId != null && !selectId.isEmpty()) {
			String sid = safe(selectId).replace("'", "");
			sb.append("window.__wantSelect='").append(sid).append("';");
			sb.append("window.__wantIndex=").append(selectIndex).append(";");
			sb.append("try{if(window.javaLog) javaLog('render: pre-seeded wantSelect=").append(sid)
					.append(" idx=").append(selectIndex).append("');}catch(e){}");
		} else {
			sb.append("window.__wantSelect=null;");
			sb.append("window.__wantIndex=-1;");
		}
		sb.append("window.__selTries=0;");
		// Ignore repeat calls for the same card - the SWT Browser fires 'completed'
		// several times and each one would otherwise re-scroll, so the selected
		// card keeps jumping out of view while pages stream in.
		sb.append("function selectCardById(id,idx){"
				+ " if(id && id===window.__selectedId){ if(window.javaLog) javaLog('selectCardById '+id+' (already selected, ignored)'); return; }"
				+ " if(window.javaLog) javaLog('selectCardById '+id+' idx='+idx);"
				+ " window.__wantSelect=id; window.__wantIndex=(typeof idx==='number'?idx:-1);"
				+ " window.__selTries=0; __applySelect(); }");
		sb.append("function jlog(m){ try{ if(window.javaLog) javaLog(m); }catch(e){} }");
		// Load pages synchronously until the wanted card is in the DOM. loadCardRange
		// is a synchronous BrowserFunction, so this cannot deadlock; the `loading`
		// flag only guards scroll re-entrancy, so we bypass it here. We keep going
		// past __wantIndex (it can be stale by a row or two after a move) until the
		// card actually appears or the list is exhausted.
		sb.append("function __ensureLoadedFor(id, wi){");
		sb.append(" var guard=0;");
		sb.append(" while(loadedUntil<window.totalCards && guard++<2000){");
		sb.append("  if(document.querySelector(\".card[data-id='\"+id+\"']\")) return true;");
		sb.append("  if(typeof wi==='number' && wi>=0 && loadedUntil>wi+pageSize){");
		sb.append("   /* past where it should be and still not found - keep scanning a bit */");
		sb.append("  }");
		sb.append("  var before=loadedUntil; loading=false; loadNextPage();");
		sb.append("  if(loadedUntil===before) break;");
		sb.append(" }");
		sb.append(" return !!document.querySelector(\".card[data-id='\"+id+\"']\");");
		sb.append("}");
		// WebKit (Linux) ignores scrollIntoView while a freshly rendered page is
		// still laying out (scrollY stays 0) - retry briefly until the card is
		// actually on screen. Edge scrolls on the first try, so this is a no-op there.
		// TRACE_PERF: where the card is shortly after the scroll (did something move it away?)
		sb.append("function __watch(card,ms){");
		sb.append(" setTimeout(function(){ try{ var r=card.getBoundingClientRect(), s=__scroller();");
		sb.append("  var g=document.getElementById('gallery'), cs=g.children, perRow=0, im=card.querySelector('img');");
		sb.append("  for(var k=1;k<cs.length;k++){ if(cs[k].offsetTop!==cs[0].offsetTop){ perRow=k; break; } }");
		sb.append("  var odd=0, oddSample=''; for(var k=0;k<cs.length;k++){ if(cs[k].offsetHeight!==331){ odd++; if(odd<4) oddSample+=' #'+k+':h='+cs[k].offsetHeight+'/img='+cs[k].querySelector('img').offsetHeight; } }");
		sb.append("  jlog('  cards='+cs.length+' with a height other than 331: '+odd+oddSample);");
		sb.append("  jlog('  layout: gallery width='+g.clientWidth+' cards per row='+perRow+' card h='+card.offsetHeight+' img h='+(im?im.offsetHeight:-1)+' img w='+(im?im.offsetWidth:-1)+' natural='+(im?im.naturalWidth+'x'+im.naturalHeight:'-')+' complete='+(im?im.complete:'-')+' viewport w='+window.innerWidth);");
		sb.append("  jlog('  after '+ms+' ms: card top='+Math.round(r.top)+' sel='+card.classList.contains('sel')+' inDom='+document.body.contains(card)+' scrollTop='+Math.round(s.scrollTop)+' scrollHeight='+s.scrollHeight+' loaded='+loadedFrom+'-'+loadedUntil); }catch(e){ jlog('  watch failed '+e); } },ms);");
		sb.append("}");
		sb.append("function __rescroll(card,n){");
		sb.append(" var r=card.getBoundingClientRect();");
		sb.append(" if(r.bottom>0 && r.top<window.innerHeight) return;");
		sb.append(" if(n>=20 || !card.classList.contains('sel')) return;");
		sb.append(" setTimeout(function(){ try{card.scrollIntoView({block:'center'});}catch(e){} __rescroll(card,n+1); },50);");
		sb.append("}");
		// The loaded part of the list starts at loadedFrom (0 = the top). The cards before it are not
		// in the page: a banner above the cards says how many, and a click goes back to the start.
		sb.append("function __banner(){");
		sb.append(" var a=document.getElementById('above'); if(!a) return;");
		sb.append(" if(loadedFrom>0){ a.textContent='\\u25B2 '+loadedFrom+' cards above \\u2013 click to show the list from the start'; a.style.display='block'; }");
		sb.append(" else a.style.display='none';");
		sb.append("}");
		sb.append("function __restartAt(s){");
		sb.append(" jlog('__restartAt '+s+' (loadedFrom='+loadedFrom+' loadedUntil='+loadedUntil+')');");
		sb.append(" document.getElementById('gallery').innerHTML='';");
		sb.append(" loadedFrom=s; loadedUntil=s; loading=false; window.__selectedId=null;");
		sb.append(" __banner(); var el=__scroller(); el.scrollTop=0;");
		sb.append(" loadNextPage();");
		sb.append("}");
		sb.append("function __jumpTo(wi){ __restartAt(Math.max(0,(Math.floor(wi/pageSize)-1)*pageSize)); }");
		sb.append("function __showFromStart(){ __restartAt(0); fillViewport(); }");
		sb.append("function __loadStep(id){");
		sb.append(" jlog('__loadStep id='+id+' loadedFrom='+loadedFrom+' loadedUntil='+loadedUntil+' wantIndex='+window.__wantIndex);");
		sb.append(" var n=0;");
		sb.append(" while(n++<3 && loadedUntil<window.totalCards && !document.querySelector(\".card[data-id='\"+id+\"']\")){");
		sb.append("  var before=loadedUntil; loading=false; loadNextPage();");
		sb.append("  if(loadedUntil===before) break;");
		sb.append(" }");
		// another card was asked for meanwhile: that request does its own loading
		sb.append(" if(window.__wantSelect!==id){ window.__loadingFor=null; return; }");
		// unknown position and still not found after a reasonable amount: give up
		sb.append(" if(loadedUntil-loadedFrom>1500+pageSize &&!document.querySelector(\".card[data-id='\"+id+\"']\")){ window.__loadingFor=null; window.__wantSelect=null; return; }");
		sb.append(" if(document.querySelector(\".card[data-id='\"+id+\"']\") || loadedUntil>=window.totalCards){");
		sb.append("  window.__loadingFor=null; __applySelect(); return;");
		sb.append(" }");
		sb.append(" setTimeout(function(){ __loadStep(id); },0);");
		sb.append("}");
		sb.append("function __applySelect(){");
		sb.append(" var id=window.__wantSelect; if(!id) return;");
		// too early to load pages - keep __wantSelect, __start applies it
		sb.append(" if(typeof window.loadCardRange!=='function') return;");
		// A card deep in the list (the selection kept across a sort or a filter): load the pages
		// in small steps, giving the application back its events in between, instead of one
		// uninterrupted run of thousands of pages that freezes it.
		sb.append(" if(!document.querySelector(\".card[data-id='\"+id+\"']\") && loadedUntil<window.totalCards){");
		sb.append("  if(window.__loadingFor===id) return;");
		// Far from what is loaded (before it, or thousands of cards after it): every page loaded makes
		// the browser slower (125 000 cards = minutes). Start the loaded part just before the card.
		sb.append("  var wi=window.__wantIndex;");
		sb.append("  if(typeof wi==='number' && wi>=0 && (wi<loadedFrom || wi-loadedUntil>400)) __jumpTo(wi);");
		sb.append("  else if(!(typeof wi==='number' && wi>=0) && loadedUntil-loadedFrom>1500){ jlog('__applySelect: position unknown, not loaded id='+id); window.__wantSelect=null; return; }");
		sb.append("  window.__loadingFor=id; __loadStep(id); return;");
		sb.append(" }");
		sb.append(" __ensureLoadedFor(id, window.__wantIndex);");
		sb.append(" var card=document.querySelector(\".card[data-id='\"+id+\"']\");");
		sb.append(" jlog('__applySelect id='+id+' found='+(!!card)+' loaded='+loadedUntil+'/'+window.totalCards+' tries='+window.__selTries+' scrollY='+window.scrollY);");
		sb.append(" if(card){");
		sb.append("  var prev=document.querySelectorAll('.card.sel');");
		sb.append("  for(var i=0;i<prev.length;i++) prev[i].classList.remove('sel');");
		sb.append("  card.classList.add('sel');");
		// scroll ONLY if the card is fully off-screen - otherwise leave the view
		// exactly where it is (a nudge shifts every card and hides the selection).
		sb.append("  if(window.__selectedId!==id){");
		sb.append("   var r=card.getBoundingClientRect();");
		sb.append("   var off=(r.bottom<=0 || r.top>=window.innerHeight);");
		sb.append("   jlog('  card rect top='+Math.round(r.top)+' bottom='+Math.round(r.bottom)+' innerH='+window.innerHeight+' offscreen='+off);");
		sb.append("   if(off){ try{card.scrollIntoView({block:'center'});}catch(e){} jlog('  scrolled, scrollTop now '+Math.round(__scroller().scrollTop)); if(window.javaLog){ __watch(card,300); __watch(card,1500); __watch(card,4000); } __rescroll(card,0); }");
		sb.append("  }");
		sb.append("  window.__selectedId=id; window.__wantSelect=null;");
		sb.append(" } else {");
		// Not in this list at all (id belongs to a card that was moved away, or a
		// stale page about to be replaced by a fresh render). Give up quietly - no
		// retry spin, no leftover highlight hunt.
		sb.append("  jlog('__applySelect gave up, id not in list: '+id);");
		sb.append("  window.__wantSelect=null;");
		sb.append(" }");
		sb.append("}");

		// GALLERY_CSS gives html/body height:100% + overflow:auto, so the element
		// that actually scrolls is <body>, not the window: window 'scroll' never
		// fired, window.scrollY stayed 0 and body.offsetHeight always equalled
		// the window height - infinite scroll never loaded past the first pages.
		// Work with whichever element scrolls, and measure the gallery itself.
		sb.append("function __scroller(){");
		sb.append(" var b=document.body;");
		sb.append(" if(b && b.scrollHeight>b.clientHeight+1 && getComputedStyle(b).overflowY!=='visible') return b;");
		sb.append(" return document.scrollingElement||document.documentElement;");
		sb.append("}");
		sb.append("function __nearBottom(){");
		sb.append(" var el=__scroller();");
		sb.append(" return el.scrollTop + el.clientHeight >= el.scrollHeight - 300;");
		sb.append("}");

		// SAFE viewport fill (NO while loop)
		sb.append("function fillViewport(){");
		sb.append(" var g=document.getElementById('gallery');");
		sb.append(" if(loadedUntil < window.totalCards && g && g.offsetHeight < window.innerHeight + 100){");
		sb.append("    loadNextPage();");
		sb.append(" }");
		sb.append("}");

		// Infinite scroll - capture phase so a scrolling <body> (or any inner
		// element) is seen too; 'scroll' itself does not bubble
		sb.append("document.addEventListener('scroll', function(){");
		sb.append(" if(__nearBottom()){");
		sb.append("  loadNextPage();");
		sb.append(" }");
		sb.append("}, true);");

		// Resize handling
		sb.append("window.addEventListener('resize', function(){");
		sb.append(" fillViewport();");
		sb.append("});");

		// Initial load. Edge binds BrowserFunctions before the page's own scripts
		// run, but WebKit (Linux) only once the page has loaded - calling
		// loadCardRange right away there threw and the gallery stayed empty. Wait
		// for it (n=0, i.e. Edge, behaves exactly as before), then apply any
		// selection that arrived while waiting.
		sb.append("function __start(n){");
		sb.append(" if(typeof window.loadCardRange!=='function'){");
		sb.append("  if(n<250) setTimeout(function(){__start(n+1);},20);");
		sb.append("  else jlog('loadCardRange never became available');");
		sb.append("  return;");
		sb.append(" }");
		sb.append(" loadNextPage();");
		sb.append(" fillViewport();");
		sb.append(" if(n>0 && window.__wantSelect) __applySelect();");
		sb.append("}");
		sb.append("__start(0);");

		sb.append("</script>");

		// Reuse your existing selection JS (GALLERY_JS)
		sb.append("<script>").append(GALLERY_JS).append("</script>");

		sb.append("</body></html>");

		return sb.toString();
	}

	// ============================================================
	// CSS
	// ============================================================

	private static final String GALLERY_CSS = "html, body {" + "  margin: 0;" + "  padding: 0;" + "  width: 100%;"
			+ "  height: 100%;" + "  overflow: auto;" + "}" + ".gallery {" + "  padding: 8px;" + "  background: white;"
			+ "  color: black;" + "  font-family: sans-serif;" + "  width: 100%;" + "}" + ".card {"
			+ "  position: relative;" + "  display: inline-block;" + "  margin: 6px;" + "  cursor: pointer;"
			+ "  vertical-align: top;" + "}" + ".card-inner {" + "  position: relative;" + "  width: 220px;" + "}"
			// aspect-ratio: the height of a card before its image is loaded - without it the cards grow
			// as the images arrive and push a card revealed by a scroll away from the screen
			+ ".card img {" + "  width: 100%;" + "  height: 307px;" + "  object-fit: contain;"
			+ "  border-radius: 4px;" + "  box-shadow: 0 0 4px #000;"
			+ "  display: block;" + "}"
			// badges row UNDER the image - never drawn on the card image itself
			// (Scryfall image guidelines: no stamps/overlays, keep the artist &
			// copyright line visible). Always present, fixed height, so every
			// card in a row has the same height.
			+ ".badges {" + "  display: flex;" + "  gap: 4px;" + "  height: 20px;" + "  margin-top: 4px;"
			+ "  align-items: center;" + "}"
			+ ".badge {" + "  padding: 0 8px;" + "  border-radius: 10px;" + "  font-size: 12px;"
			+ "  font-weight: bold;" + "  line-height: 18px;" + "  white-space: nowrap;" + "}"
			+ ".count-badge {" + "  background: #333;" + "  color: #fff;" + "  border: 1px solid #333;" + "}"
			+ ".proxy-badge {" + "  background: #d32f2f;" + "  color: #fff;" + "  border: 1px solid #b71c1c;" + "}"
			+ ".group-title {" + "  display: block;"
			+ "  max-width: 100%;" + "  white-space: normal;" + "  word-break: break-word;" + "  margin-bottom: 4px;"
			+ "  font-size: 14px;" + "  font-weight: bold;" + "}"
			// selection ring drawn OUTSIDE the image (box-shadow spread) - no
			// layout change / scrollbar, and nothing covers the card
			+ ".card.sel img {" + "  box-shadow: 0 0 0 4px #1E90FF;" + "}"
			// proxy copy: a dashed frame AROUND the image (outline-offset keeps it
			// off the card) + the "Proxy" badge below - the image itself is untouched
			+ ".card.proxy .card-inner {" + "  outline: 2px dashed #d32f2f;" + "  outline-offset: 3px;"
			+ "  border-radius: 4px;" + "}";

	// ============================================================
	// JS
	// ============================================================
	private static final String GALLERY_JS = "document.addEventListener('click', function(e) {"
			// Swallow stray clicks while the gallery is still settling after an
			// auto-select move: cards keep streaming in and reflowing, so a card
			// can slide under the cursor and steal the selection right when the
			// click lands. The user's real 'pick another card' clicks happen when
			// the view is idle, so a short dead-zone is safe.
			+ "  var now = Date.now();"
			+ "  if (now - (window.__renderedAt || 0) < 700"
			+ "      || (typeof loading !== 'undefined' && loading)"
			+ "      || now - (window.__lastLoadAt || 0) < 300) {"
			+ "    if (window.jlog) jlog('click ignored (gallery still settling)');"
			+ "    return;"
			+ "  }"
			+ "  var target = e.target || e.srcElement;" + "  var node = target;" + "  var card = null;"
			+ "  while (node && node !== document) {" + "    var cls = node.className || '';"
			+ "    if (typeof cls === 'string' && cls.split(' ').indexOf('card') !== -1) {" + "      card = node;"
			+ "      break;" + "    }" + "    node = node.parentNode;" + "  }" + "  if (!card) return;"
			+ "  var id = card.getAttribute('data-id');" + "  if (!id) return;"
			+ "  var prev = document.querySelectorAll('.card.sel');"
			+ "  for (var i = 0; i < prev.length; i++) prev[i].classList.remove('sel');"
			+ "  card.classList.add('sel');"
			+ "  if (window.javaSelectCard) { window.javaSelectCard(id); }" + "});";

}
