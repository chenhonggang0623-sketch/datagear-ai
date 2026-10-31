/*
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
 */

package org.datagear.ai.schema;

import java.util.ArrayList;
import java.util.List;

/**
 * 表选择结果，含候选与最终选中表，用于评测召回率。
 *
 * @author datagear@163.com
 *
 */
public class TableSelectionResult
{
	private List<String> candidateTables = new ArrayList<String>();

	private List<String> selectedTables = new ArrayList<String>();

	public TableSelectionResult()
	{
		super();
	}

	public TableSelectionResult(List<String> candidateTables, List<String> selectedTables)
	{
		super();
		this.candidateTables = (candidateTables == null ? new ArrayList<String>() : candidateTables);
		this.selectedTables = (selectedTables == null ? new ArrayList<String>() : selectedTables);
	}

	public List<String> getCandidateTables()
	{
		return candidateTables;
	}

	public void setCandidateTables(List<String> candidateTables)
	{
		this.candidateTables = candidateTables;
	}

	public List<String> getSelectedTables()
	{
		return selectedTables;
	}

	public void setSelectedTables(List<String> selectedTables)
	{
		this.selectedTables = selectedTables;
	}
}
