#*******************************************************************************
# Copyright (c) 2026 Renesas Electronics Europe.
#
# This program and the accompanying materials
# are made available under the terms of the Eclipse Public License 2.0
# which accompanies this distribution, and is available at
# https://www.eclipse.org/legal/epl-2.0/
#
# SPDX-License-Identifier: EPL-2.0
#*******************************************************************************

# Generates a CMake project with many source files, for the responsiveness test in
# selection-linking.md. The project builds an executable.
#
# Usage:
#   cmake -DDIR=<new project folder> [-DCOUNT=<number of source files, default 500>] -P generate-many-files.cmake

if(NOT DIR)
	message(FATAL_ERROR "Usage: cmake -DDIR=<new project folder> [-DCOUNT=500] -P generate-many-files.cmake")
endif()
if(NOT DEFINED COUNT)
	set(COUNT 500)
endif()
if(NOT COUNT MATCHES "^[1-9][0-9]*$")
	message(FATAL_ERROR "COUNT must be a positive number: ${COUNT}")
endif()
if(EXISTS "${DIR}")
	message(FATAL_ERROR "${DIR} already exists. Give a new folder.")
endif()

get_filename_component(NAME "${DIR}" NAME)
set(FILES_PER_FOLDER 50)
math(EXPR LAST "${COUNT} - 1")

set(SOURCES "")
foreach(I RANGE ${LAST})
	math(EXPR FOLDER "${I} / ${FILES_PER_FOLDER}")
	set(FILE "src/folder${FOLDER}/file${I}")
	file(WRITE "${DIR}/${FILE}.h" "#pragma once\n\nint function${I}(int value);\n")
	file(WRITE "${DIR}/${FILE}.c" "#include \"file${I}.h\"\n\nint function${I}(int value) {\n\treturn value + ${I};\n}\n")
	string(APPEND SOURCES "\n\t${FILE}.c")
endforeach()

file(WRITE "${DIR}/main.c" "#include <stdio.h>\n#include \"src/folder0/file0.h\"\n\nint main(void) {\n\tprintf(\"%d\\n\", function0(1));\n\treturn 0;\n}\n")
file(WRITE "${DIR}/CMakeLists.txt" "cmake_minimum_required(VERSION 3.10)\nproject(${NAME} C)\n\nadd_executable(${NAME}\n\tmain.c${SOURCES}\n)\n")

message(STATUS "Generated ${NAME} with ${COUNT} source files in ${DIR}")
