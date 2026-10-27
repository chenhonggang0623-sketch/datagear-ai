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
<#include "../include/page_import.ftl">
<#include "../include/html_doctype.ftl">
<html>
<head>
<#include "../include/html_head.ftl">
<title>
	<@spring.message code='ai.notification' />
	<#include "../include/html_app_name_suffix.ftl">
</title>
</head>
<body class="p-card no-border h-screen m-0">
<#include "../include/page_obj.ftl">
<div id="${pid}" class="page page-manager page-table h-full flex flex-column overflow-auto">
	<div class="page-header grid grid-nogutter align-items-center p-1 flex-grow-0">
		<div class="col-12 md:col-6">
			<h3 class="m-0"><@spring.message code='ai.notification' /></h3>
		</div>
		<div class="operations col-12 flex gap-1 flex-wrap md:justify-content-end md:col-6">
			<p-button label="<@spring.message code='ai.notification.markRead' />" @click="onMarkRead"></p-button>
			<p-button label="<@spring.message code='ai.notification.open' />" @click="onOpen"></p-button>
		</div>
	</div>
	<div class="page-content flex-grow-1 overflow-auto">
		<p-datatable :value="pm.items" :loading="pm.loading" :scrollable="true" scroll-height="flex"
			v-model:selection="pm.selectedItems" selection-mode="multiple" data-key="id" striped-rows>
			<p-column selection-mode="multiple" :frozen="true" class="col-check"></p-column>
			<p-column field="title" header="<@spring.message code='ai.notification.title' />"></p-column>
			<p-column field="content" header="<@spring.message code='ai.notification.content' />"></p-column>
			<p-column field="createTime" header="<@spring.message code='ai.notification.time' />"></p-column>
			<p-column field="read" header="<@spring.message code='ai.notification.read' />">
				<template #body="{data}">
					{{data.read ? "<@spring.message code='ai.notification.read' />" : "<@spring.message code='ai.notification.unread' />"}}
				</template>
			</p-column>
		</p-datatable>
		<div v-if="pm.items.length==0" class="text-color-secondary p-2">
			<@spring.message code='ai.notification.empty' />
		</div>
	</div>
</div>
<script>
(function(po)
{
	po.vuePageModel(
	{
		items: [],
		selectedItems: [],
		loading: false
	});

	po.vueMethod(
	{
		onMarkRead: function()
		{
			var pm = po.vuePageModel();

			if(pm.selectedItems.length == 0)
			{
				$.tipWarn("<@spring.message code='pleaseSelectAtLeastOne' />");
				return;
			}

			po.ajax("/ai/notification/markRead",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: { ids: $.map(pm.selectedItems, function(item){ return item.id; }) },
				success: function()
				{
					po.loadNotifications();
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.saveFailed' />");
				}
			});
		},

		onOpen: function()
		{
			var pm = po.vuePageModel();

			if(pm.selectedItems.length != 1)
			{
				$.tipWarn("<@spring.message code='pleaseSelectOnlyOne' />");
				return;
			}

			var item = pm.selectedItems[0];

			if(item.link)
				window.open(po.concatContextPath(item.link), "_blank");
		}
	});

	po.loadNotifications = function()
	{
		var pm = po.vuePageModel();

		pm.loading = true;

		po.ajax("/ai/notification/pagingQueryData",
		{
			type: "POST",
			contentType: "application/json",
			dataType: "json",
			data: {},
			success: function(pagingData)
			{
				pm.items = pagingData.items || [];
				pm.selectedItems = [];
			},
			complete: function()
			{
				pm.loading = false;
			}
		});
	};

	po.vueMounted(function()
	{
		po.loadNotifications();
	});
})
(${pid});
</script>
<#include "../include/page_vue_mount.ftl" />
</body>
</html>
