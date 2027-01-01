################################################################################
# Automatically-generated file. Do not edit!
################################################################################

S_UPPER_SRCS += \
${addprefix $(ROOT)/, \
}

CPP_SRCS += \
${addprefix $(ROOT)/, \
}

CC_SRCS += \
${addprefix $(ROOT)/, \
}

C_SRCS += \
${addprefix $(ROOT)/, \
test20.c \
}

C_UPPER_SRCS += \
${addprefix $(ROOT)/, \
}

CXX_SRCS += \
${addprefix $(ROOT)/, \
}

S_SRCS += \
${addprefix $(ROOT)/, \
}

# Each subdirectory must supply rules for building sources it contributes
%.o: $(ROOT)/%.c
	@echo 'Building file: $<'
	@echo gcc -DNDEBUG -DPROFILE -O1 -pg -Wall -c -fmessage-length=0 -o $@ $<
	@gcc -DNDEBUG -DPROFILE -O1 -pg -Wall -c -fmessage-length=0 -o $@ $< && \
	echo -n $(@:%.o=%.d) '' > $(@:%.o=%.d) && \
	gcc -MM -MG -P -w -DNDEBUG -DPROFILE -O1 -pg -Wall -c -fmessage-length=0  $< >> $(@:%.o=%.d)
	@echo 'Finished building: $<'
	@echo ' '


