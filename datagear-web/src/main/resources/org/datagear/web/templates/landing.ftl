<#--
 *
 * Copyright 2018-present datagear.tech
 *
 * This file is part of DataGear.
 *
 * DataGear is free software: you can redistribute it and/or modify it under the terms of
 * the GNU Lesser General Public License as published by the Free Software Foundation,
 * either version 3 of the License, or (at your option) any later version.
 *
 * DataGear is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License along with DataGear.
 * If not, see <https://www.gnu.org/licenses/>.
 *
-->
<#include "include/page_import.ftl">
<#include "include/html_doctype.ftl">
<html lang="zh-CN">
<head>
<meta charset="utf-8" />
<meta name="description" content="DataGear 是开源免费的数据可视化分析平台，连接 SQL、CSV、Excel、HTTP、JSON 等数据源，自由制作图表与看板。" />
<meta name="viewport" content="width=device-width,initial-scale=1.0" />
<link href="${contextPath}/favicon.ico" type="images/x-icon" rel="shortcut icon" />
<link href="${contextPath}/static/css/landing.css" type="text/css" rel="stylesheet" />
<title>DataGear - <@spring.message code='landing.title' /></title>
</head>
<body class="lg">
<div class="lg-progress" aria-hidden="true"><span></span></div>
<header class="lg-nav">
	<a class="lg-brand" href="${contextPath}/">DataGear</a>
	<nav class="lg-nav-links" aria-label="<@spring.message code='landing.nav.label' />">
		<a href="#flow"><@spring.message code='landing.nav.flow' /></a>
		<a href="#ai"><@spring.message code='landing.nav.ai' /></a>
		<a href="#selfhost"><@spring.message code='landing.nav.selfhost' /></a>
	</nav>
	<a class="lg-nav-action" href="${contextPath}/login"><@spring.message code='module.login' /></a>
</header>

<main>
<section class="hero" aria-labelledby="heroTitle">
	<div class="hero-sky">
		<div class="hero-sun" aria-hidden="true"></div>
		<div class="hero-copy">
			<h1 id="heroTitle"><@spring.message code='landing.hero.title' /></h1>
			<p class="hero-sub"><@spring.message code='landing.hero.sub' /></p>
			<div class="hero-actions">
				<a class="btn btn-primary" href="${contextPath}/login"><@spring.message code='landing.hero.cta.primary' /></a>
				<a class="btn btn-secondary" href="#flow"><@spring.message code='landing.hero.cta.secondary' /></a>
			</div>
		</div>
	</div>

	<div class="hero-sea" aria-hidden="true">
		<div class="sea-beam sea-beam-1"></div>
		<div class="sea-beam sea-beam-2"></div>
		<div class="sea-beam sea-beam-3"></div>
		<span class="bubble b1"></span>
		<span class="bubble b2"></span>
		<span class="bubble b3"></span>
		<span class="bubble b4"></span>
		<span class="bubble b5"></span>
	</div>

	<div class="wave-layer" aria-hidden="true">
		<svg class="wave wave-back" viewBox="0 0 2880 120" preserveAspectRatio="none">
			<path d="M0,52 C180,28 360,28 540,52 C720,76 900,76 1080,52 C1260,28 1350,28 1440,52 C1620,28 1800,28 1980,52 C2160,76 2340,76 2520,52 C2700,28 2790,28 2880,52 L2880,120 L0,120 Z"></path>
		</svg>
		<svg class="wave wave-mid" viewBox="0 0 2880 120" preserveAspectRatio="none">
			<path d="M0,70 C200,44 400,96 600,70 C800,44 1000,96 1200,70 C1400,44 1600,96 1800,70 C2000,44 2200,96 2400,70 C2600,44 2800,96 2880,70 L2880,120 L0,120 Z"></path>
		</svg>
		<svg class="wave wave-front" viewBox="0 0 2880 120" preserveAspectRatio="none">
			<path d="M0,92 C240,66 480,112 720,92 C960,72 1200,112 1440,92 C1680,66 1920,112 2160,92 C2400,72 2640,112 2880,92 L2880,120 L0,120 Z"></path>
		</svg>
	</div>
</section>

<section class="flow" id="flow" aria-labelledby="flowTitle">
	<div class="flow-head">
		<h2 id="flowTitle"><@spring.message code='landing.flow.title' /></h2>
		<p><@spring.message code='landing.flow.sub' /></p>
	</div>
	<ol class="flow-list">
		<li>
			<span class="flow-word"><@spring.message code='landing.flow.1.word' /></span>
			<span class="flow-text"><@spring.message code='landing.flow.1.text' /></span>
		</li>
		<li>
			<span class="flow-word"><@spring.message code='landing.flow.2.word' /></span>
			<span class="flow-text"><@spring.message code='landing.flow.2.text' /></span>
		</li>
		<li>
			<span class="flow-word"><@spring.message code='landing.flow.3.word' /></span>
			<span class="flow-text"><@spring.message code='landing.flow.3.text' /></span>
		</li>
		<li>
			<span class="flow-word"><@spring.message code='landing.flow.4.word' /></span>
			<span class="flow-text"><@spring.message code='landing.flow.4.text' /></span>
		</li>
	</ol>
</section>

<section class="ai" id="ai" aria-labelledby="aiTitle">
	<div class="ai-copy">
		<h2 id="aiTitle"><@spring.message code='landing.ai.title' /></h2>
		<p><@spring.message code='landing.ai.text1' /></p>
		<p><@spring.message code='landing.ai.text2' /></p>
	</div>
	<figure class="ai-demo" aria-label="<@spring.message code='landing.ai.demo.label' />">
		<p class="ai-ask"><@spring.message code='landing.ai.ask' /></p>
		<pre class="ai-sql"><code>SELECT c.NAME AS 客户, SUM(o.AMOUNT) AS 订单总额
FROM orders o
JOIN customers c ON o.CUSTOMER_ID = c.ID
GROUP BY c.NAME
ORDER BY 订单总额 DESC;</code></pre>
		<figcaption><@spring.message code='landing.ai.caption' /></figcaption>
	</figure>
</section>

<section class="selfhost" id="selfhost" aria-labelledby="selfhostTitle">
	<h2 id="selfhostTitle"><@spring.message code='landing.selfhost.title' /></h2>
	<div class="selfhost-grid">
		<div class="selfhost-intro">
			<p class="selfhost-lead"><@spring.message code='landing.selfhost.lead' /></p>
			<p class="selfhost-note"><@spring.message code='landing.selfhost.lead2' /></p>
		</div>
		<ul class="selfhost-points">
			<li><@spring.message code='landing.selfhost.point1' /></li>
			<li><@spring.message code='landing.selfhost.point2' /></li>
			<li><@spring.message code='landing.selfhost.point3' /></li>
		</ul>
	</div>
</section>
</main>

<footer class="lg-footer">
	<div class="lg-footer-brand">DataGear</div>
	<div class="lg-footer-meta">
		<span><@spring.message code='landing.footer.desc' /></span>
		<span>Copyright 2018-2026 datagear.tech</span>
	</div>
</footer>

<script>
(function()
{
	var reduceMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
	var nav = document.querySelector('.lg-nav');
	var progress = document.querySelector('.lg-progress span');
	var heroSea = document.querySelector('.hero-sea');
	var waves = document.querySelectorAll('.wave');
	var title = document.getElementById('heroTitle');

	if(!reduceMotion && title)
	{
		var text = title.textContent;
		title.textContent = '';

		for(var i=0; i<text.length; i++)
		{
			var span = document.createElement('span');
			span.className = 'split-char';
			span.style.setProperty('--i', i);
			span.textContent = text.charAt(i);
			title.appendChild(span);
		}
	}

	function onScroll()
	{
		var y = window.scrollY || document.documentElement.scrollTop;
		var max = document.documentElement.scrollHeight - window.innerHeight;
		var ratio = (max > 0 ? Math.min(1, Math.max(0, y / max)) : 0);

		if(progress)
			progress.style.transform = 'scaleX(' + ratio + ')';

		if(nav)
			nav.classList.toggle('is-stuck', y > 24);

		if(!reduceMotion && heroSea && waves.length > 0 && y < window.innerHeight)
		{
			heroSea.style.transform = 'translateY(' + (y * 0.06) + 'px)';

			for(var j=0; j<waves.length; j++)
				waves[j].style.setProperty('--parallax', (y * (0.03 + j * 0.015)) + 'px');
		}
	}

	window.addEventListener('scroll', onScroll, { passive: true });
	onScroll();

	var magnet = document.querySelector('.btn-primary');

	if(!reduceMotion && magnet && window.matchMedia('(pointer: fine)').matches)
	{
		magnet.addEventListener('pointermove', function(e)
		{
			var r = magnet.getBoundingClientRect();
			var dx = e.clientX - (r.left + r.width / 2);
			var dy = e.clientY - (r.top + r.height / 2);
			magnet.style.transform = 'translate(' + (dx * 0.12) + 'px,' + (dy * 0.16) + 'px)';
		});

		magnet.addEventListener('pointerleave', function()
		{
			magnet.style.transform = '';
		});
	}

	var cards = document.querySelectorAll('.flow-list li, .ai-demo');

	for(var c=0; c<cards.length; c++)
	{
		cards[c].classList.add('spotlight');

		cards[c].addEventListener('pointermove', function(e)
		{
			var r = this.getBoundingClientRect();
			this.style.setProperty('--mx', (e.clientX - r.left) + 'px');
			this.style.setProperty('--my', (e.clientY - r.top) + 'px');
		});
	}

	if(!reduceMotion && 'IntersectionObserver' in window)
	{
		var targets = document.querySelectorAll('.flow-head, .flow-list li, .ai-copy, .ai-demo, .selfhost h2, .selfhost-grid');

		for(var i=0; i<targets.length; i++)
			targets[i].classList.add('reveal');

		var observer = new IntersectionObserver(function(entries)
		{
			for(var j=0; j<entries.length; j++)
			{
				if(entries[j].isIntersecting)
				{
					entries[j].target.classList.add('reveal-in');
					observer.unobserve(entries[j].target);
				}
			}
		}, { rootMargin: "0px 0px -10% 0px", threshold: 0.1 });

		for(var k=0; k<targets.length; k++)
			observer.observe(targets[k]);
	}
})();
</script>
</body>
</html>
