# Makefile for Chisel and FPGA
# This should be executed in the container.

check-devcontainer:
	@if [ "$$IN_DEVCONTAINER" != "true" ]; then \
		echo "Error: This should be executed in dev container" >&2; \
		exit 1; \
	fi

check-host:
	@if [ "$$IN_DEVCONTAINER" == "true" ]; then \
		echo "Error: This should be executed in host" >&2; \
		exit 1; \
	fi

# Following commands should be executed in devcontainer.
sbt-fhd: check-devcontainer
	make -f Makefile-sbt fhd

sbt-vga: check-devcontainer
	make -f Makefile-sbt vga

sbt-test: check-devcontainer
	make -f Makefile-sbt test

# Following commands should be executed outside container.

arty-fhd: check-host
	make -f Makefile-arty fhd

arty-vga: check-host
	make -f Makefile-arty vga

arty-load: check-host
	make -f Makefile-arty load

# Following commands can be executed in both devcontainer and host.
clean:
	make -f Makefile-sbt clean
	make -f Makefile-arty clean

.PHONY: hdl test bit synth load clean