module B2_MODULE
use UN_MODULE
use CR_MODULE

contains

logical function BLOG1() 
	BLOG1 = .false.
end function BLOG1
logical function BLOG2()
		BLOG2 = .true.
end function BLOG2
subroutine BB()
    call B1SUB()
end subroutine BB
subroutine B1SUB()
end subroutine B1SUB
subroutine BC()
end subroutine BC
end module B2_MODULE
