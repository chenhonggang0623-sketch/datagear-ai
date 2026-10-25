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
<meta name="theme-color" content="#000000" />
<link href="${contextPath}/favicon.ico" type="images/x-icon" rel="shortcut icon" />
<link href="${contextPath}/static/css/landing.css?v=${clientCacheCode}" type="text/css" rel="stylesheet" />
<title>DataGear - <@spring.message code='landing.title' /></title>
</head>
<body class="lg">
<div class="lg-cursor" aria-hidden="true"></div>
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
	<div class="hero-scene" aria-hidden="true">
		<div class="hero-glow"></div>
		<div class="hero-stars"></div>

		<div class="ocean">
			<div class="ocean-grid"></div>
			<svg class="ocean-waves" viewBox="0 0 2880 360" preserveAspectRatio="none">
				<defs>
					<linearGradient id="waveStroke" x1="0" y1="0" x2="1" y2="0">
						<stop offset="0" stop-color="#2997ff" stop-opacity="0.05"></stop>
						<stop offset="0.35" stop-color="#64d2ff" stop-opacity="0.75"></stop>
						<stop offset="0.65" stop-color="#2997ff" stop-opacity="0.55"></stop>
						<stop offset="1" stop-color="#2997ff" stop-opacity="0.05"></stop>
					</linearGradient>
				</defs>
				<path class="wave-line w1" d="M0,60 C240,20 480,20 720,60 C960,100 1200,100 1440,60 C1680,20 1920,20 2160,60 C2400,100 2640,100 2880,60"></path>
				<path class="wave-line w2" d="M0,110 C300,64 600,156 900,110 C1200,64 1500,156 1800,110 C2100,64 2400,156 2700,110 C2760,101 2820,101 2880,110"></path>
				<path class="wave-line w3" d="M0,170 C360,120 720,220 1080,170 C1440,120 1800,220 2160,170 C2520,120 2700,200 2880,170"></path>
				<path class="wave-line w4" d="M0,240 C400,196 800,284 1200,240 C1600,196 2000,284 2400,240 C2600,218 2740,262 2880,240"></path>
			</svg>

			<div class="ocean-beams">
				<i class="beam beam-1"></i>
				<i class="beam beam-2"></i>
				<i class="beam beam-3"></i>
				<i class="beam beam-4"></i>
			</div>
			<div class="ocean-particles"></div>
		</div>
	</div>

	<div class="hero-copy">
		<h1 id="heroTitle"><@spring.message code='landing.hero.title' /></h1>
		<p class="hero-sub"><@spring.message code='landing.hero.sub' /></p>
		<div class="hero-actions">
			<a class="btn btn-primary" href="${contextPath}/login"><@spring.message code='landing.hero.cta.primary' /></a>
			<a class="btn btn-ghost" href="#flow"><@spring.message code='landing.hero.cta.secondary' /></a>
		</div>
	</div>

	<a class="hero-scroll" href="#flow" aria-label="<@spring.message code='landing.hero.scroll' />">
		<span></span>
	</a>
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
		<div class="ai-demo-bar" aria-hidden="true">
			<i></i><i></i><i></i>
		</div>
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

<section class="cta" aria-labelledby="ctaTitle">
	<h2 id="ctaTitle"><@spring.message code='landing.cta.title' /></h2>
	<p><@spring.message code='landing.cta.text' /></p>
	<a class="btn btn-primary" href="${contextPath}/login"><@spring.message code='landing.cta.button' /></a>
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
	var finePointer = window.matchMedia && window.matchMedia('(pointer: fine)').matches;
	var nav = document.querySelector('.lg-nav');
	var progress = document.querySelector('.lg-progress span');
	var title = document.getElementById('heroTitle');
	var ocean = document.querySelector('.ocean');
	var glow = document.querySelector('.hero-glow');
	var cursor = document.querySelector('.lg-cursor');

	// 星空与水下粒子
	function spawn(container, count, className)
	{
		if(!container)
			return;

		for(var i=0; i<count; i++)
		{
			var el = document.createElement('span');
			el.className = className;
			el.style.left = (Math.random() * 100) + '%';
			el.style.top = (Math.random() * 100) + '%';
			el.style.setProperty('--d', (2 + Math.random() * 6).toFixed(2) + 's');
			el.style.setProperty('--o', (0.15 + Math.random() * 0.5).toFixed(2));
			el.style.setProperty('--s', (1 + Math.random() * 2).toFixed(1) + 'px');
			container.appendChild(el);
		}
	}

	if(!reduceMotion)
	{
		spawn(document.querySelector('.hero-stars'), 70, 'star');
		spawn(document.querySelector('.ocean-particles'), 34, 'particle');
	}

	// 标题逐字浮现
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

		if(!reduceMotion && ocean && y < window.innerHeight)
			ocean.style.transform = 'translateY(' + (y * 0.12) + 'px)';
	}

	window.addEventListener('scroll', onScroll, { passive: true });
	onScroll();

	// 鼠标光晕
	if(!reduceMotion && finePointer)
	{
		var glowX = 0, glowY = 0, curX = 0, curY = 0;

		document.addEventListener('pointermove', function(e)
		{
			glowX = e.clientX;
			glowY = e.clientY;

			if(cursor)
			{
				cursor.style.opacity = '1';
				cursor.style.transform = 'translate(' + e.clientX + 'px,' + e.clientY + 'px)';
			}
		});

		document.addEventListener('pointerleave', function()
		{
			if(cursor)
				cursor.style.opacity = '0';
		});

		(function follow()
		{
			curX += (glowX - curX) * 0.08;
			curY += (glowY - curY) * 0.08;

			if(glow)
			{
				glow.style.setProperty('--gx', curX + 'px');
				glow.style.setProperty('--gy', curY + 'px');
			}

			requestAnimationFrame(follow);
		})();
	}

	// 主按钮磁吸
	var magnet = document.querySelector('.btn-primary');

	if(!reduceMotion && magnet && finePointer)
	{
		magnet.addEventListener('pointermove', function(e)
		{
			var r = magnet.getBoundingClientRect();
			var dx = e.clientX - (r.left + r.width / 2);
			var dy = e.clientY - (r.top + r.height / 2);
			magnet.style.transform = 'translate(' + (dx * 0.14) + 'px,' + (dy * 0.2) + 'px)';
		});

		magnet.addEventListener('pointerleave', function()
		{
			magnet.style.transform = '';
		});
	}

	// 卡片聚光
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

	// 滚动入场
	if(!reduceMotion && 'IntersectionObserver' in window)
	{
		var targets = document.querySelectorAll('.flow-head, .flow-list li, .ai-copy, .ai-demo, .selfhost h2, .selfhost-grid, .cta h2, .cta p, .cta .btn');

		for(var t=0; t<targets.length; t++)
			targets[t].classList.add('reveal');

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
