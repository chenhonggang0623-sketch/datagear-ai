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
	<@spring.message code='ai.reportTask' />
	<#include "../include/html_app_name_suffix.ftl">
</title>
</head>
<body class="p-card no-border h-screen m-0">
<#include "../include/page_obj.ftl">
<div id="${pid}" class="page page-manager page-table h-full flex flex-column overflow-auto">
	<div class="page-header grid grid-nogutter align-items-center p-1 flex-grow-0">
		<div class="col-12 md:col-4">
			<h3 class="m-0"><@spring.message code='ai.reportTask' /></h3>
		</div>
		<div class="operations col-12 flex gap-1 flex-wrap md:justify-content-end md:col-8">
			<p-button label="<@spring.message code='add' />" @click="onAdd"></p-button>
			<p-button label="<@spring.message code='edit' />" @click="onEdit"></p-button>
			<p-button label="<@spring.message code='ai.reportTask.runNow' />" @click="onRunNow"></p-button>
			<p-button label="<@spring.message code='ai.reportTask.enable' />" @click="onSetEnabled"></p-button>
			<p-button label="<@spring.message code='ai.reportTask.history' />" @click="onHistory"></p-button>
			<p-button label="<@spring.message code='delete' />" class="p-button-danger" @click="onDelete"></p-button>
		</div>
	</div>
	<div class="page-content flex-grow-1 overflow-auto">
		<p-datatable :value="pm.tasks" :loading="pm.loading" :scrollable="true" scroll-height="flex"
			:resizable-columns="true" column-resize-mode="expand"
			v-model:selection="pm.selectedItems" selection-mode="multiple" data-key="id" striped-rows>
			<p-column selection-mode="multiple" :frozen="true" class="col-check"></p-column>
			<p-column field="name" header="<@spring.message code='ai.reportTask.name' />"></p-column>
			<p-column field="cron" header="<@spring.message code='ai.reportTask.cron' />"></p-column>
			<p-column field="dashboardId" header="<@spring.message code='ai.reportTask.dashboard' />"></p-column>
			<p-column field="recipients" header="<@spring.message code='ai.reportTask.recipients' />"></p-column>
			<p-column field="enabled" header="<@spring.message code='ai.reportTask.enabled' />">
				<template #body="{data}">
					{{formatEnabled(data)}}
				</template>
			</p-column>
			<p-column field="lastRunTime" header="<@spring.message code='ai.reportTask.lastRunTime' />"></p-column>
			<p-column field="lastResult" header="<@spring.message code='ai.reportTask.lastResult' />"></p-column>
		</p-datatable>
	</div>

	<p-dialog :header="pm.form.title" append-to="body" position="center"
		:dismissable-mask="true" :modal="true" :style="{width:'36rem'}"
		v-model:visible="pm.form.show">
		<div class="page page-form">
			<form class="flex flex-column">
				<div class="page-form-content flex-grow-1 px-2 py-1 overflow-y-auto">
					<div class="field grid">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.reportTask.name' /></label>
						<div class="field-input col-12">
							<p-inputtext v-model="pm.form.data.name" class="input w-full" maxlength="200">
							</p-inputtext>
						</div>
					</div>
					<div class="field grid">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.reportTask.dashboard' /></label>
						<div class="field-input col-12">
							<div class="p-inputgroup">
								<p-inputtext v-model="pm.form.dashboardLabel" readonly class="input"></p-inputtext>
								<p-button type="button" label="<@spring.message code='select' />"
									@click="onSelectDashboard"></p-button>
							</div>
						</div>
					</div>
					<div class="field grid">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.reportTask.cron' /></label>
						<div class="field-input col-12">
							<p-inputtext v-model="pm.form.data.cron" class="input w-full" maxlength="100"
								placeholder="0 0 8 * * ?">
							</p-inputtext>
						</div>
					</div>
					<div class="field grid">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.reportTask.recipients' /></label>
						<div class="field-input col-12">
							<p-inputtext v-model="pm.form.data.recipients" class="input w-full" maxlength="1000"
								placeholder="<@spring.message code='ai.reportTask.recipients.placeholder' />">
							</p-inputtext>
						</div>
					</div>
					<div class="field grid">
						<div class="field-input col-12 flex align-items-center gap-2">
							<p-checkbox v-model="pm.form.data.enabled" :binary="true"></p-checkbox>
							<label><@spring.message code='ai.reportTask.enabled' /></label>
						</div>
					</div>
				</div>
				<div class="page-form-foot flex-grow-0 flex justify-content-center gap-2 pt-2">
					<p-button type="button" label="<@spring.message code='save' />"
						:loading="pm.form.saving" @click="onSave"></p-button>
					<p-button type="button" label="<@spring.message code='close' />" class="p-button-secondary"
						@click="pm.form.show=false"></p-button>
				</div>
			</form>
		</div>
	</p-dialog>

	<p-dialog :header="<@spring.message code='ai.reportTask.history' />" append-to="body" position="center"
		:dismissable-mask="true" :modal="true" :style="{width:'44rem'}"
		v-model:visible="pm.history.show">
		<p-datatable :value="pm.history.items" :scrollable="true" scroll-height="360px" striped-rows>
			<p-column field="startTime" header="<@spring.message code='ai.reportTask.startTime' />"></p-column>
			<p-column field="endTime" header="<@spring.message code='ai.reportTask.endTime' />"></p-column>
			<p-column field="success" header="<@spring.message code='ai.reportTask.success' />">
				<template #body="{data}">
					{{data.success ? "<@spring.message code='yes' />" : "<@spring.message code='no' />"}}
				</template>
			</p-column>
			<p-column field="message" header="<@spring.message code='ai.reportTask.lastResult' />"></p-column>
		</p-datatable>
	</p-dialog>
</div>
<#include "../include/page_boolean_options.ftl" />
<script>
(function(po)
{
	po.vuePageModel(
	{
		tasks: [],
		selectedItems: [],
		loading: false,
		form:
		{
			show: false,
			title: "",
			saving: false,
			dashboardLabel: "",
			data: {}
		},
		history:
		{
			show: false,
			items: []
		}
	});

	po.vueMethod(
	{
		formatEnabled: function(data)
		{
			return po.formatBooleanValue(data.enabled);
		},

		onAdd: function()
		{
			var pm = po.vuePageModel();

			pm.form.title = "<@spring.message code='add' />";
			pm.form.dashboardLabel = "";
			pm.form.data = { id: "", name: "", cron: "0 0 8 * * ?", dashboardId: "", recipients: "", enabled: true };
			pm.form.show = true;
		},

		onEdit: function()
		{
			var pm = po.vuePageModel();

			if(pm.selectedItems.length != 1)
			{
				$.tipWarn("<@spring.message code='pleaseSelectOnlyOne' />");
				return;
			}

			var item = pm.selectedItems[0];

			pm.form.title = "<@spring.message code='edit' />";
			pm.form.dashboardLabel = item.dashboardId;
			pm.form.data =
			{
				id: item.id,
				name: item.name,
				cron: item.cron,
				dashboardId: item.dashboardId,
				recipients: item.recipients,
				enabled: item.enabled
			};
			pm.form.show = true;
		},

		onSelectDashboard: function()
		{
			po.openSelect("/dashboard/select", function(dashboard)
			{
				var pm = po.vuePageModel();
				pm.form.data.dashboardId = dashboard.id;
				pm.form.dashboardLabel = dashboard.name;
			});
		},

		onSave: function()
		{
			var pm = po.vuePageModel();
			var data = pm.form.data;

			if(!data.name || !data.cron || !data.dashboardId)
			{
				$.tipWarn("<@spring.message code='ai.reportTask.requiredTip' />");
				return;
			}

			pm.form.saving = true;

			po.ajax((data.id ? "/ai/reportTask/saveEdit" : "/ai/reportTask/saveAdd"),
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: data,
				success: function()
				{
					pm.form.show = false;
					po.loadTasks();
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.saveFailed' />");
				},
				complete: function()
				{
					pm.form.saving = false;
				}
			});
		},

		onDelete: function()
		{
			var pm = po.vuePageModel();

			if(pm.selectedItems.length == 0)
			{
				$.tipWarn("<@spring.message code='pleaseSelectAtLeastOne' />");
				return;
			}

			if(!window.confirm("<@spring.message code='ai.reportTask.confirmDelete' />"))
				return;

			po.ajax("/ai/reportTask/delete",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: { ids: $.map(pm.selectedItems, function(item){ return item.id; }) },
				success: function()
				{
					po.loadTasks();
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.deleteFailed' />");
				}
			});
		},

		onSetEnabled: function()
		{
			var pm = po.vuePageModel();

			if(pm.selectedItems.length != 1)
			{
				$.tipWarn("<@spring.message code='pleaseSelectOnlyOne' />");
				return;
			}

			var item = pm.selectedItems[0];

			po.ajax("/ai/reportTask/setEnabled",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: { id: item.id, enabled: !item.enabled },
				success: function()
				{
					po.loadTasks();
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.saveFailed' />");
				}
			});
		},

		onRunNow: function()
		{
			var pm = po.vuePageModel();

			if(pm.selectedItems.length != 1)
			{
				$.tipWarn("<@spring.message code='pleaseSelectOnlyOne' />");
				return;
			}

			po.ajax("/ai/reportTask/runNow",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: { id: pm.selectedItems[0].id },
				success: function(data)
				{
					if(data.success)
						$.tipSuccess("<@spring.message code='ai.reportTask.runSuccess' />");
					else
						$.tipError("<@spring.message code='ai.reportTask.runFailed' />");

					po.loadTasks();
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.reportTask.runFailed' />");
				}
			});
		},

		onHistory: function()
		{
			var pm = po.vuePageModel();

			if(pm.selectedItems.length != 1)
			{
				$.tipWarn("<@spring.message code='pleaseSelectOnlyOne' />");
				return;
			}

			po.getJson("/ai/reportTask/history", { taskId: pm.selectedItems[0].id }, function(items)
			{
				pm.history.items = items;
				pm.history.show = true;
			});
		}
	});

	po.openSelect = function(url, callback)
	{
		po.openTableDialog(url,
		{
			width: "55vw",
			position: "right",
			closeOnEscape: true,
			pageParam: { select: callback }
		});
	};

	po.loadTasks = function()
	{
		var pm = po.vuePageModel();

		pm.loading = true;

		po.ajax("/ai/reportTask/pagingQueryData",
		{
			type: "POST",
			contentType: "application/json",
			dataType: "json",
			data: {},
			success: function(pagingData)
			{
				pm.tasks = pagingData.items || [];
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
		po.loadTasks();
	});
})
(${pid});
</script>
<#include "../include/page_vue_mount.ftl" />
</body>
</html>
