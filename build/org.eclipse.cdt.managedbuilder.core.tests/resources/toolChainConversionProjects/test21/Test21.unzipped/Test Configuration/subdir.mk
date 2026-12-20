################################################################################
# Automatically-generated file. Do not edit!
################################################################################

C_SRCS += \
${addprefix $(ROOT)/, \
test21.c \
}

# Each subdirectory must supply rules for building sources it contributes
%.o: $(ROOT)/%.c
	@echo 'Building file: $<'
	@echo gcc -O2 -g -Wall -c -fmessage-length=0 -o$@ $<
	@gcc -O2 -g -Wall -c -fmessage-length=0 -o$@ $< && \
	echo -n $(@:%.o=%.d) $(dir $@) > $(@:%.o=%.d) && \
	gcc -MM -MG -P -w -O2 -g -Wall -c -fmessage-length=0  $< >> $(@:%.o=%.d)
	@echo 'Finished building: $<'
	@echo ' '


